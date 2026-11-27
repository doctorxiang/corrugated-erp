package com.corrugated.erp.modules.base.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.Result;
import com.corrugated.erp.modules.base.entity.*;
import com.corrugated.erp.modules.base.service.BaseDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/base")
public class BaseDataController {
    @Autowired private BaseDataService service;

    // 客户/供应商
    @GetMapping("/partners")
    public Result<?> pagePartners(@RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "20") int size,
                                  @RequestParam(required = false) String type) {
        return Result.ok(service.pagePartners(new Page<>(page, size), type));
    }
    @GetMapping("/partners/all")
    public Result<?> listPartners(@RequestParam(required = false) String type) {
        return Result.ok(service.listPartners(type));
    }
    @PostMapping("/partners")
    public Result<?> savePartner(@RequestBody BasePartner p) { service.savePartner(p); return Result.ok(p); }
    @PutMapping("/partners")
    public Result<?> updatePartner(@RequestBody BasePartner p) { service.updatePartner(p); return Result.ok(); }
    @DeleteMapping("/partners/{id}")
    public Result<?> deletePartner(@PathVariable Long id) { service.deletePartner(id); return Result.ok(); }

    // 原纸
    @GetMapping("/papers")
    public Result<?> pagePapers(@RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.pagePapers(new Page<>(page, size)));
    }
    @GetMapping("/papers/all")
    public Result<?> listPapers() { return Result.ok(service.listPapers()); }
    @PostMapping("/papers")
    public Result<?> savePaper(@RequestBody BasePaper p) { service.savePaper(p); return Result.ok(p); }
    @PutMapping("/papers")
    public Result<?> updatePaper(@RequestBody BasePaper p) { service.updatePaper(p); return Result.ok(); }
    @DeleteMapping("/papers/{id}")
    public Result<?> deletePaper(@PathVariable Long id) { service.deletePaper(id); return Result.ok(); }

    // 产品
    @GetMapping("/products")
    public Result<?> pageProducts(@RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.pageProducts(new Page<>(page, size)));
    }
    @GetMapping("/products/all")
    public Result<?> listProducts() { return Result.ok(service.listProducts()); }
    @GetMapping("/products/{id}")
    public Result<?> getProduct(@PathVariable Long id) { return Result.ok(service.getProduct(id)); }
    @PostMapping("/products")
    public Result<?> saveProduct(@RequestBody BaseProduct p) { service.saveProduct(p); return Result.ok(p); }
    @PutMapping("/products")
    public Result<?> updateProduct(@RequestBody BaseProduct p) { service.updateProduct(p); return Result.ok(); }
    @DeleteMapping("/products/{id}")
    public Result<?> deleteProduct(@PathVariable Long id) { service.deleteProduct(id); return Result.ok(); }

    // 计价规则
    @GetMapping("/rules")
    public Result<?> listRules() { return Result.ok(service.listRules()); }
    @PostMapping("/rules")
    public Result<?> saveRule(@RequestBody PricingRule r) { service.saveRule(r); return Result.ok(r); }
    @PutMapping("/rules")
    public Result<?> updateRule(@RequestBody PricingRule r) { service.updateRule(r); return Result.ok(); }
}
