package com.corrugated.erp.modules.sales.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.BusinessException;
import com.corrugated.erp.config.RabbitMQConfig;
import com.corrugated.erp.engine.PricingEngine;
import com.corrugated.erp.modules.base.entity.BaseProduct;
import com.corrugated.erp.modules.base.mapper.BaseProductMapper;
import com.corrugated.erp.modules.finance.service.FinanceService;
import com.corrugated.erp.modules.sales.entity.SaleOrder;
import com.corrugated.erp.modules.sales.entity.SaleOrderItem;
import com.corrugated.erp.modules.sales.mapper.SaleOrderItemMapper;
import com.corrugated.erp.modules.sales.mapper.SaleOrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
public class SaleOrderService {
    @Autowired private SaleOrderMapper orderMapper;
    @Autowired private SaleOrderItemMapper itemMapper;
    @Autowired private BaseProductMapper productMapper;
    @Autowired private PricingEngine pricingEngine;
    @Autowired private RabbitTemplate rabbitTemplate;
    @Autowired private FinanceService financeService;

    public IPage<SaleOrder> page(Page<SaleOrder> page, String status) {
        return orderMapper.selectPage(page, Wrappers.<SaleOrder>lambdaQuery()
                .eq(status != null && !status.isBlank(), SaleOrder::getStatus, status)
                .orderByDesc(SaleOrder::getId));
    }

    public SaleOrder getDetail(Long id) {
        SaleOrder order = orderMapper.selectById(id);
        if (order == null) throw new BusinessException("订单不存在");
        return order;
    }

    public List<SaleOrderItem> getItems(Long orderId) {
        return itemMapper.selectList(Wrappers.<SaleOrderItem>lambdaQuery()
                .eq(SaleOrderItem::getOrderId, orderId));
    }

    /** 新建订单（含明细），并发送RabbitMQ事件 */
    @Transactional
    public SaleOrder create(SaleOrder order, List<SaleOrderItem> items) {
        if (order.getOrderNo() == null || order.getOrderNo().isBlank()) {
            order.setOrderNo("SO" + System.currentTimeMillis());
        }
        if (order.getOrderDate() == null) order.setOrderDate(LocalDate.now());
        order.setStatus("pending");
        orderMapper.insert(order);

        BigDecimal total = BigDecimal.ZERO;
        if (items != null) {
            for (SaleOrderItem item : items) {
                item.setOrderId(order.getId());
                if (item.getAmount() == null && item.getUnitPrice() != null && item.getQuantity() != null) {
                    item.setAmount(item.getUnitPrice().multiply(item.getQuantity()).setScale(2, java.math.RoundingMode.HALF_UP));
                }
                if (item.getAmount() != null) total = total.add(item.getAmount());
                itemMapper.insert(item);
            }
        }
        order.setTotalAmount(total);
        orderMapper.updateById(order);

        // 自动生成应收账款
        financeService.createReceivableFromOrder(order);

        // 发送订单创建事件
        Map<String, Object> event = new HashMap<>();
        event.put("orderId", order.getId());
        event.put("orderNo", order.getOrderNo());
        event.put("amount", total);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.RK_SALE_CREATED, event);
        log.info("销售订单创建并发送事件: {}", order.getOrderNo());
        return order;
    }

    public void updateStatus(Long id, String status) {
        SaleOrder order = orderMapper.selectById(id);
        if (order == null) throw new BusinessException("订单不存在");
        order.setStatus(status);
        orderMapper.updateById(order);
    }

    /** 报价：调用计价引擎 */
    public PricingEngine.PriceResult quote(Long productId, String priceType, Integer printColors, BigDecimal profitRate) {
        PricingEngine.PriceRequest req = new PricingEngine.PriceRequest();
        req.setProductId(productId);
        req.setPriceType(priceType);
        req.setPrintColors(printColors);
        req.setProfitRate(profitRate);
        return pricingEngine.calculate(req);
    }
}
