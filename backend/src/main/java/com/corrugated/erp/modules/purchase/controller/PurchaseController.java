package com.corrugated.erp.modules.purchase.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.Result;
import com.corrugated.erp.modules.purchase.entity.PurchaseOrder;
import com.corrugated.erp.modules.purchase.service.PurchaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/purchase")
public class PurchaseController {
    @Autowired private PurchaseService service;

    @GetMapping("/orders")
    public Result<?> page(@RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.page(new Page<>(page, size)));
    }
    @PostMapping("/orders")
    public Result<?> save(@RequestBody PurchaseOrder o) { return Result.ok(service.save(o)); }
    @PutMapping("/orders/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        service.updateStatus(id, status);
        return Result.ok();
    }
}
