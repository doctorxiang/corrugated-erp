package com.corrugated.erp.modules.finance.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.BusinessException;
import com.corrugated.erp.modules.finance.entity.FinAp;
import com.corrugated.erp.modules.finance.entity.FinAr;
import com.corrugated.erp.modules.finance.entity.FinExpense;
import com.corrugated.erp.modules.finance.entity.FinPayment;
import com.corrugated.erp.modules.finance.mapper.FinApMapper;
import com.corrugated.erp.modules.finance.mapper.FinArMapper;
import com.corrugated.erp.modules.finance.mapper.FinExpenseMapper;
import com.corrugated.erp.modules.finance.mapper.FinPaymentMapper;
import com.corrugated.erp.modules.purchase.entity.PurchaseOrder;
import com.corrugated.erp.modules.sales.entity.SaleOrder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/**
 * 财务服务：应收应付自动生成、收付款核销、账龄分析、财务概览
 */
@Slf4j
@Service
public class FinanceService {

    @Autowired private FinArMapper arMapper;
    @Autowired private FinApMapper apMapper;
    @Autowired private FinPaymentMapper paymentMapper;
    @Autowired private FinExpenseMapper expenseMapper;

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    // 应收应付查询

    public IPage<FinAr> pageAr(Page<FinAr> page, String status, Long customerId) {
        return arMapper.selectPage(page, Wrappers.<FinAr>lambdaQuery()
                .eq(status != null && !status.isBlank(), FinAr::getStatus, status)
                .eq(customerId != null, FinAr::getCustomerId, customerId)
                .orderByDesc(FinAr::getId));
    }

    public IPage<FinAp> pageAp(Page<FinAp> page, String status, Long supplierId) {
        return apMapper.selectPage(page, Wrappers.<FinAp>lambdaQuery()
                .eq(status != null && !status.isBlank(), FinAp::getStatus, status)
                .eq(supplierId != null, FinAp::getSupplierId, supplierId)
                .orderByDesc(FinAp::getId));
    }

    public IPage<FinPayment> pagePayments(Page<FinPayment> page, String direction) {
        return paymentMapper.selectPage(page, Wrappers.<FinPayment>lambdaQuery()
                .eq(direction != null && !direction.isBlank(), FinPayment::getDirection, direction)
                .orderByDesc(FinPayment::getId));
    }

    // 自动生成应收应付

    /** 销售订单 → 应收（幂等：同一订单只生成一次） */
    @Transactional
    public FinAr createReceivableFromOrder(SaleOrder order) {
        if (order == null || order.getId() == null) return null;
        Long exists = arMapper.selectCount(Wrappers.<FinAr>lambdaQuery()
                .eq(FinAr::getSaleOrderId, order.getId())
                .eq(FinAr::getSourceType, "sale"));
        if (exists != null && exists > 0) return null;

        BigDecimal amount = order.getTotalAmount() == null ? ZERO : order.getTotalAmount();
        if (amount.compareTo(ZERO) <= 0) return null;

        LocalDate due = order.getDeliveryDate() != null
                ? order.getDeliveryDate().plusDays(30)
                : (order.getOrderDate() != null ? order.getOrderDate().plusDays(30) : LocalDate.now().plusDays(30));

        FinAr ar = new FinAr();
        ar.setArNo("AR" + System.currentTimeMillis());
        ar.setCustomerId(order.getCustomerId());
        ar.setSaleOrderId(order.getId());
        ar.setSourceType("sale");
        ar.setAmount(amount);
        ar.setReceivedAmount(ZERO);
        ar.setBalance(amount);
        ar.setDueDate(due);
        ar.setStatus("unpaid");
        ar.setRemark("销售订单" + order.getOrderNo() + "自动生成");
        arMapper.insert(ar);
        log.info("自动生成应收: {} 客户{} 金额{}", ar.getArNo(), ar.getCustomerId(), amount);
        return ar;
    }

    /** 采购订单 → 应付（幂等） */
    @Transactional
    public FinAp createPayableFromPurchase(PurchaseOrder po) {
        if (po == null || po.getId() == null) return null;
        Long exists = apMapper.selectCount(Wrappers.<FinAp>lambdaQuery()
                .eq(FinAp::getPurchaseOrderId, po.getId())
                .eq(FinAp::getSourceType, "purchase"));
        if (exists != null && exists > 0) return null;

        BigDecimal amount = po.getAmount() == null ? ZERO : po.getAmount();
        if (amount.compareTo(ZERO) <= 0) return null;

        LocalDate due = po.getOrderDate() != null ? po.getOrderDate().plusDays(30) : LocalDate.now().plusDays(30);

        FinAp ap = new FinAp();
        ap.setApNo("AP" + System.currentTimeMillis());
        ap.setSupplierId(po.getSupplierId());
        ap.setPurchaseOrderId(po.getId());
        ap.setSourceType("purchase");
        ap.setAmount(amount);
        ap.setPaidAmount(ZERO);
        ap.setBalance(amount);
        ap.setDueDate(due);
        ap.setStatus("unpaid");
        ap.setRemark("采购订单" + po.getOrderNo() + "自动生成");
        apMapper.insert(ap);
        log.info("自动生成应付: {} 供应商{} 金额{}", ap.getApNo(), ap.getSupplierId(), amount);
        return ap;
    }

    // 收付款核销

    @Data
    public static class ReceiveReq {
        private Long arId;
        private BigDecimal amount;
        private LocalDate payDate;
        private String method;
        private String remark;
        private String operator;
    }

    @Data
    public static class PayReq {
        private Long apId;
        private BigDecimal amount;
        private LocalDate payDate;
        private String method;
        private String remark;
        private String operator;
    }

    /** 收款核销：更新应收余额并记录收款流水 */
    @Transactional
    public FinPayment receive(ReceiveReq req) {
        FinAr ar = arMapper.selectById(req.getArId());
        if (ar == null) throw new BusinessException("应收单不存在");
        BigDecimal amt = req.getAmount();
        if (amt == null || amt.compareTo(ZERO) <= 0) throw new BusinessException("收款金额必须大于0");
        if (amt.compareTo(ar.getBalance()) > 0) throw new BusinessException("收款金额不能超过未收余额 " + ar.getBalance());

        BigDecimal newReceived = ar.getReceivedAmount().add(amt);
        BigDecimal newBalance = ar.getAmount().subtract(newReceived).setScale(2, RoundingMode.HALF_UP);
        ar.setReceivedAmount(newReceived);
        ar.setBalance(newBalance);
        ar.setStatus(newBalance.compareTo(ZERO) == 0 ? "paid" : "partial");
        arMapper.updateById(ar);

        FinPayment p = buildPayment("in", ar.getCustomerId(), "customer", amt, req.getPayDate(), req.getMethod(), "ar", ar.getId(), req.getRemark(), req.getOperator());
        paymentMapper.insert(p);
        log.info("收款核销: 应收{} 本次{} 余额{}", ar.getArNo(), amt, newBalance);
        return p;
    }

    /** 付款核销 */
    @Transactional
    public FinPayment pay(PayReq req) {
        FinAp ap = apMapper.selectById(req.getApId());
        if (ap == null) throw new BusinessException("应付单不存在");
        BigDecimal amt = req.getAmount();
        if (amt == null || amt.compareTo(ZERO) <= 0) throw new BusinessException("付款金额必须大于0");
        if (amt.compareTo(ap.getBalance()) > 0) throw new BusinessException("付款金额不能超过未付余额 " + ap.getBalance());

        BigDecimal newPaid = ap.getPaidAmount().add(amt);
        BigDecimal newBalance = ap.getAmount().subtract(newPaid).setScale(2, RoundingMode.HALF_UP);
        ap.setPaidAmount(newPaid);
        ap.setBalance(newBalance);
        ap.setStatus(newBalance.compareTo(ZERO) == 0 ? "paid" : "partial");
        apMapper.updateById(ap);

        FinPayment p = buildPayment("out", ap.getSupplierId(), "supplier", amt, req.getPayDate(), req.getMethod(), "ap", ap.getId(), req.getRemark(), req.getOperator());
        paymentMapper.insert(p);
        log.info("付款核销: 应付{} 本次{} 余额{}", ap.getApNo(), amt, newBalance);
        return p;
    }

    private FinPayment buildPayment(String direction, Long partnerId, String partnerType, BigDecimal amount,
                                    LocalDate payDate, String method, String refType, Long refId,
                                    String remark, String operator) {
        FinPayment p = new FinPayment();
        p.setPaymentNo((("in".equals(direction) ? "RC" : "PY")) + System.currentTimeMillis());
        p.setDirection(direction);
        p.setPartnerId(partnerId);
        p.setPartnerType(partnerType);
        p.setAmount(amount);
        p.setPayDate(payDate == null ? LocalDate.now() : payDate);
        p.setMethod(method == null ? "bank" : method);
        p.setRefType(refType);
        p.setRefId(refId);
        p.setRemark(remark);
        p.setOperator(operator);
        return p;
    }

    // 账龄分析

    @Data
    public static class AgingBucket {
        private String name;
        private BigDecimal amount;
        private long count;
        public AgingBucket(String name) { this.name = name; this.amount = ZERO; this.count = 0; }
    }

    @Data
    public static class AgingResult {
        private List<AgingBucket> buckets;
        private BigDecimal totalBalance;
        private BigDecimal overdueBalance;
        private BigDecimal totalAmount;
        private long totalCount;
    }

    /** 应收账款账龄分析（按到期日距今天数分桶） */
    public AgingResult aging() {
        List<FinAr> list = arMapper.selectList(Wrappers.<FinAr>lambdaQuery()
                .gt(FinAr::getBalance, ZERO));
        if (list == null) list = Collections.emptyList();
        LocalDate today = LocalDate.now();

        Map<String, AgingBucket> bucketMap = new LinkedHashMap<>();
        for (String name : Arrays.asList("未到期", "逾期1-30天", "逾期31-60天", "逾期61-90天", "逾期90天以上")) {
            bucketMap.put(name, new AgingBucket(name));
        }
        BigDecimal totalBalance = ZERO, totalAmount = ZERO, overdue = ZERO;

        for (FinAr ar : list) {
            BigDecimal bal = ar.getBalance() == null ? ZERO : ar.getBalance();
            totalBalance = totalBalance.add(bal);
            totalAmount = totalAmount.add(ar.getAmount() == null ? ZERO : ar.getAmount());
            String bucket = bucketOf(ar.getDueDate(), today);
            AgingBucket b = bucketMap.get(bucket);
            b.setAmount(b.getAmount().add(bal));
            b.setCount(b.getCount() + 1);
            if (!"未到期".equals(bucket)) overdue = overdue.add(bal);
        }

        AgingResult r = new AgingResult();
        r.setBuckets(new ArrayList<>(bucketMap.values()));
        r.setTotalBalance(totalBalance.setScale(2, RoundingMode.HALF_UP));
        r.setOverdueBalance(overdue.setScale(2, RoundingMode.HALF_UP));
        r.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        r.setTotalCount(list.size());
        return r;
    }

    /** 判断账龄桶 */
    static String bucketOf(LocalDate dueDate, LocalDate today) {
        if (dueDate == null || !dueDate.isBefore(today)) return "未到期";
        long days = java.time.temporal.ChronoUnit.DAYS.between(dueDate, today);
        if (days <= 30) return "逾期1-30天";
        if (days <= 60) return "逾期31-60天";
        if (days <= 90) return "逾期61-90天";
        return "逾期90天以上";
    }

    // 财务概览

    public Map<String, Object> summary() {
        List<FinAr> ars = arMapper.selectList(null);
        List<FinAp> aps = apMapper.selectList(null);
        if (ars == null) ars = Collections.emptyList();
        if (aps == null) aps = Collections.emptyList();

        BigDecimal arTotal = sum(ars, FinAr::getAmount);
        BigDecimal arBalance = sum(ars, FinAr::getBalance);
        BigDecimal apTotal = sumAp(aps, FinAp::getAmount);
        BigDecimal apBalance = sumAp(aps, FinAp::getBalance);
        LocalDate today = LocalDate.now();
        BigDecimal overdueAr = ars.stream()
                .filter(a -> a.getDueDate() != null && a.getDueDate().isBefore(today) && a.getBalance() != null && a.getBalance().compareTo(ZERO) > 0)
                .map(FinAr::getBalance).reduce(ZERO, BigDecimal::add);

        // 本月收付
        YearMonth current = YearMonth.from(today);
        List<FinPayment> payments = paymentMapper.selectList(null);
        if (payments == null) payments = Collections.emptyList();
        BigDecimal monthIn = ZERO, monthOut = ZERO;
        for (FinPayment p : payments) {
            if (p.getPayDate() == null) continue;
            if (YearMonth.from(p.getPayDate()).equals(current)) {
                if ("in".equals(p.getDirection())) monthIn = monthIn.add(p.getAmount() == null ? ZERO : p.getAmount());
                else if ("out".equals(p.getDirection())) monthOut = monthOut.add(p.getAmount() == null ? ZERO : p.getAmount());
            }
        }

        // 本月费用
        List<FinExpense> expenses = expenseMapper.selectList(null);
        if (expenses == null) expenses = Collections.emptyList();
        BigDecimal monthExpense = expenses.stream()
                .filter(e -> e.getExpenseDate() != null && YearMonth.from(e.getExpenseDate()).equals(current))
                .map(e -> e.getAmount() == null ? ZERO : e.getAmount())
                .reduce(ZERO, BigDecimal::add);

        Map<String, Object> map = new HashMap<>();
        map.put("arTotal", arTotal.setScale(2, RoundingMode.HALF_UP));
        map.put("arBalance", arBalance.setScale(2, RoundingMode.HALF_UP));
        map.put("overdueAr", overdueAr.setScale(2, RoundingMode.HALF_UP));
        map.put("apTotal", apTotal.setScale(2, RoundingMode.HALF_UP));
        map.put("apBalance", apBalance.setScale(2, RoundingMode.HALF_UP));
        map.put("monthReceived", monthIn.setScale(2, RoundingMode.HALF_UP));
        map.put("monthPaid", monthOut.setScale(2, RoundingMode.HALF_UP));
        map.put("netCash", monthIn.subtract(monthOut).setScale(2, RoundingMode.HALF_UP));
        map.put("monthExpense", monthExpense.setScale(2, RoundingMode.HALF_UP));
        map.put("arCount", ars.size());
        map.put("apCount", aps.size());
        map.put("cashflowSeries", cashflowSeries(payments, today));
        return map;
    }

    /** 近6个月收付款趋势 */
    private List<Map<String, Object>> cashflowSeries(List<FinPayment> payments, LocalDate today) {
        List<Map<String, Object>> series = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = YearMonth.from(today).minusMonths(i);
            BigDecimal in = ZERO, out = ZERO;
            for (FinPayment p : payments) {
                if (p.getPayDate() == null || !YearMonth.from(p.getPayDate()).equals(ym)) continue;
                BigDecimal amt = p.getAmount() == null ? ZERO : p.getAmount();
                if ("in".equals(p.getDirection())) in = in.add(amt);
                else out = out.add(amt);
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("month", ym.getMonthValue() + "月");
            m.put("received", in.setScale(2, RoundingMode.HALF_UP));
            m.put("paid", out.setScale(2, RoundingMode.HALF_UP));
            series.add(m);
        }
        return series;
    }

    private BigDecimal sum(List<FinAr> list, java.util.function.Function<FinAr, BigDecimal> f) {
        return list.stream().map(f).filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
    }
    private BigDecimal sumAp(List<FinAp> list, java.util.function.Function<FinAp, BigDecimal> f) {
        return list.stream().map(f).filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
    }

    // 费用管理

    public IPage<FinExpense> pageExpense(Page<FinExpense> page, String category) {
        return expenseMapper.selectPage(page, Wrappers.<FinExpense>lambdaQuery()
                .eq(category != null && !category.isBlank(), FinExpense::getCategory, category)
                .orderByDesc(FinExpense::getExpenseDate));
    }

    public FinExpense saveExpense(FinExpense e) {
        if (e.getExpenseNo() == null || e.getExpenseNo().isBlank()) e.setExpenseNo("EX" + System.currentTimeMillis());
        if (e.getExpenseDate() == null) e.setExpenseDate(LocalDate.now());
        if (e.getStatus() == null) e.setStatus("pending");
        expenseMapper.insert(e);
        return e;
    }

    public void approveExpense(Long id) {
        FinExpense e = expenseMapper.selectById(id);
        if (e != null) { e.setStatus("approved"); expenseMapper.updateById(e); }
    }

    public void deleteExpense(Long id) { expenseMapper.deleteById(id); }
}
