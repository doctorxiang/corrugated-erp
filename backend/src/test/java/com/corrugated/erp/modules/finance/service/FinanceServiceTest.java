package com.corrugated.erp.modules.finance.service;

import com.corrugated.erp.common.BusinessException;
import com.corrugated.erp.modules.finance.entity.FinAr;
import com.corrugated.erp.modules.finance.entity.FinPayment;
import com.corrugated.erp.modules.finance.mapper.FinApMapper;
import com.corrugated.erp.modules.finance.mapper.FinArMapper;
import com.corrugated.erp.modules.finance.mapper.FinExpenseMapper;
import com.corrugated.erp.modules.finance.mapper.FinPaymentMapper;
import com.corrugated.erp.modules.sales.entity.SaleOrder;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 财务服务单元测试：账龄分桶、收款核销、超额拦截、应收生成幂等
 */
class FinanceServiceTest {

    @Mock private FinArMapper arMapper;
    @Mock private FinApMapper apMapper;
    @Mock private FinPaymentMapper paymentMapper;
    @Mock private FinExpenseMapper expenseMapper;
    @InjectMocks private FinanceService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testAgingBuckets() {
        LocalDate today = LocalDate.of(2026, 11, 27);
        assertEquals("未到期", FinanceService.bucketOf(null, today), "空到期日应归未到期");
        assertEquals("未到期", FinanceService.bucketOf(today, today), "当日到期未逾期");
        assertEquals("未到期", FinanceService.bucketOf(today.plusDays(5), today));
        assertEquals("逾期1-30天", FinanceService.bucketOf(today.minusDays(10), today));
        assertEquals("逾期1-30天", FinanceService.bucketOf(today.minusDays(30), today), "边界30天");
        assertEquals("逾期31-60天", FinanceService.bucketOf(today.minusDays(31), today));
        assertEquals("逾期61-90天", FinanceService.bucketOf(today.minusDays(75), today));
        assertEquals("逾期90天以上", FinanceService.bucketOf(today.minusDays(120), today));
    }

    @Test
    void testReceiveWriteOff() {
        FinAr ar = new FinAr();
        ar.setId(1L);
        ar.setArNo("AR001");
        ar.setCustomerId(2L);
        ar.setAmount(new BigDecimal("1000.00"));
        ar.setReceivedAmount(BigDecimal.ZERO);
        ar.setBalance(new BigDecimal("1000.00"));
        ar.setStatus("unpaid");
        when(arMapper.selectById(1L)).thenReturn(ar);

        FinanceService.ReceiveReq req = new FinanceService.ReceiveReq();
        req.setArId(1L);
        req.setAmount(new BigDecimal("400.00"));
        req.setMethod("bank");

        FinPayment p = service.receive(req);

        assertEquals(0, new BigDecimal("600.00").compareTo(ar.getBalance()), "余额应为600");
        assertEquals("partial", ar.getStatus(), "部分收款状态应为partial");
        assertEquals("in", p.getDirection());
        assertEquals(0, new BigDecimal("400.00").compareTo(p.getAmount()));
        verify(arMapper).updateById(ar);
        verify(paymentMapper).insert(any(FinPayment.class));
    }

    @Test
    void testReceiveFullPaid() {
        FinAr ar = new FinAr();
        ar.setId(2L);
        ar.setAmount(new BigDecimal("800.00"));
        ar.setReceivedAmount(new BigDecimal("300.00"));
        ar.setBalance(new BigDecimal("500.00"));
        ar.setStatus("partial");
        when(arMapper.selectById(2L)).thenReturn(ar);

        FinanceService.ReceiveReq req = new FinanceService.ReceiveReq();
        req.setArId(2L);
        req.setAmount(new BigDecimal("500.00"));
        service.receive(req);

        assertEquals(0, BigDecimal.ZERO.compareTo(ar.getBalance()));
        assertEquals("paid", ar.getStatus(), "全额收款后状态应为paid");
    }

    @Test
    void testOverpayThrows() {
        FinAr ar = new FinAr();
        ar.setId(3L);
        ar.setAmount(new BigDecimal("1000.00"));
        ar.setReceivedAmount(BigDecimal.ZERO);
        ar.setBalance(new BigDecimal("1000.00"));
        when(arMapper.selectById(3L)).thenReturn(ar);

        FinanceService.ReceiveReq req = new FinanceService.ReceiveReq();
        req.setArId(3L);
        req.setAmount(new BigDecimal("1500.00"));
        assertThrows(BusinessException.class, () -> service.receive(req), "超额收款应被拦截");
    }

    @Test
    void testReceivableGenerationIdempotent() {
        when(arMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        SaleOrder order = new SaleOrder();
        order.setId(10L);
        order.setOrderNo("SO10");
        order.setCustomerId(1L);
        order.setTotalAmount(new BigDecimal("5000.00"));
        FinAr result = service.createReceivableFromOrder(order);
        assertNull(result, "已存在的应收不应重复生成");
        verify(arMapper, never()).insert(any(FinAr.class));
    }

    @Test
    void testReceivableGeneratedOnce() {
        when(arMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        SaleOrder order = new SaleOrder();
        order.setId(11L);
        order.setOrderNo("SO11");
        order.setCustomerId(1L);
        order.setTotalAmount(new BigDecimal("5000.00"));
        order.setOrderDate(LocalDate.of(2026, 11, 1));
        FinAr result = service.createReceivableFromOrder(order);
        assertNotNull(result);
        assertEquals(0, new BigDecimal("5000.00").compareTo(result.getAmount()));
        assertEquals(0, new BigDecimal("5000.00").compareTo(result.getBalance()));
        assertEquals("unpaid", result.getStatus());
        verify(arMapper).insert(any(FinAr.class));
    }
}
