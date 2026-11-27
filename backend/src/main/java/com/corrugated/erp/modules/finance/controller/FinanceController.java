package com.corrugated.erp.modules.finance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.Result;
import com.corrugated.erp.modules.finance.entity.FinExpense;
import com.corrugated.erp.modules.finance.service.FinanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/finance")
public class FinanceController {

    @Autowired private FinanceService service;

    // 应收
    @GetMapping("/ar")
    public Result<?> pageAr(@RequestParam(defaultValue = "1") int page,
                            @RequestParam(defaultValue = "20") int size,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) Long customerId) {
        return Result.ok(service.pageAr(new Page<>(page, size), status, customerId));
    }

    @PostMapping("/ar/receive")
    public Result<?> receive(@RequestBody FinanceService.ReceiveReq req) {
        return Result.ok(service.receive(req));
    }

    // 应付
    @GetMapping("/ap")
    public Result<?> pageAp(@RequestParam(defaultValue = "1") int page,
                            @RequestParam(defaultValue = "20") int size,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) Long supplierId) {
        return Result.ok(service.pageAp(new Page<>(page, size), status, supplierId));
    }

    @PostMapping("/ap/pay")
    public Result<?> pay(@RequestBody FinanceService.PayReq req) {
        return Result.ok(service.pay(req));
    }

    // 收付款流水
    @GetMapping("/payments")
    public Result<?> pagePayments(@RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "20") int size,
                                  @RequestParam(required = false) String direction) {
        return Result.ok(service.pagePayments(new Page<>(page, size), direction));
    }

    // 账龄分析
    @GetMapping("/aging")
    public Result<?> aging() {
        return Result.ok(service.aging());
    }

    // 财务概览
    @GetMapping("/summary")
    public Result<?> summary() {
        return Result.ok(service.summary());
    }

    // 费用管理
    @GetMapping("/expenses")
    public Result<?> pageExpense(@RequestParam(defaultValue = "1") int page,
                                 @RequestParam(defaultValue = "20") int size,
                                 @RequestParam(required = false) String category) {
        return Result.ok(service.pageExpense(new Page<>(page, size), category));
    }

    @PostMapping("/expenses")
    public Result<?> saveExpense(@RequestBody FinExpense e) {
        return Result.ok(service.saveExpense(e));
    }

    @PutMapping("/expenses/{id}/approve")
    public Result<?> approveExpense(@PathVariable Long id) {
        service.approveExpense(id);
        return Result.ok();
    }

    @DeleteMapping("/expenses/{id}")
    public Result<?> deleteExpense(@PathVariable Long id) {
        service.deleteExpense(id);
        return Result.ok();
    }
}
