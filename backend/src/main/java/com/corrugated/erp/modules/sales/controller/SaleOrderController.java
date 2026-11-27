package com.corrugated.erp.modules.sales.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.Result;
import com.corrugated.erp.engine.PricingEngine;
import com.corrugated.erp.modules.sales.entity.SaleOrder;
import com.corrugated.erp.modules.sales.entity.SaleOrderItem;
import com.corrugated.erp.modules.sales.service.SaleOrderService;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/sales")
public class SaleOrderController {
    @Autowired private SaleOrderService service;

    @GetMapping("/orders")
    public Result<?> page(@RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "20") int size,
                          @RequestParam(required = false) String status) {
        return Result.ok(service.page(new Page<>(page, size), status));
    }
    @GetMapping("/orders/{id}")
    public Result<?> detail(@PathVariable Long id) {
        SaleOrder o = service.getDetail(id);
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("order", o);
        data.put("items", service.getItems(id));
        return Result.ok(data);
    }
    @GetMapping("/orders/{id}/items")
    public Result<?> items(@PathVariable Long id) { return Result.ok(service.getItems(id)); }

    @Data
    public static class CreateReq {
        private SaleOrder order;
        private List<SaleOrderItem> items;
    }
    @PostMapping("/orders")
    public Result<?> create(@RequestBody CreateReq req) {
        return Result.ok(service.create(req.getOrder(), req.getItems()));
    }
    @PutMapping("/orders/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        service.updateStatus(id, status);
        return Result.ok();
    }

    /** 报价（规格计价引擎） */
    @Data
    public static class QuoteReq {
        private Long productId;
        private String priceType;
        private Integer printColors;
        private BigDecimal profitRate;
    }
    @PostMapping("/quote")
    public Result<?> quote(@RequestBody QuoteReq req) {
        return Result.ok(service.quote(req.getProductId(), req.getPriceType(), req.getPrintColors(), req.getProfitRate()));
    }
}
