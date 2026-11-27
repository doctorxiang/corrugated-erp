package com.corrugated.erp.modules.production.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.Result;
import com.corrugated.erp.engine.SchedulingEngine;
import com.corrugated.erp.modules.production.entity.ProductionPlan;
import com.corrugated.erp.modules.production.service.ProductionService;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/production")
public class ProductionController {
    @Autowired private ProductionService service;

    @GetMapping("/plans")
    public Result<?> page(@RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.page(new Page<>(page, size)));
    }
    @GetMapping("/plans/{id}/tasks")
    public Result<?> tasks(@PathVariable Long id) { return Result.ok(service.getTasks(id)); }

    @Data
    public static class PlanReq {
        private List<SchedulingEngine.TaskInput> inputs;
        private LocalDate planDate;
        private String machine;
    }
    /** 排产预览（不落库） */
    @PostMapping("/preview")
    public Result<?> preview(@RequestBody PlanReq req) {
        return Result.ok(service.preview(req.getInputs()));
    }
    /** 生成排程（落库+MQ） */
    @PostMapping("/plans")
    public Result<?> generate(@RequestBody PlanReq req) {
        return Result.ok(service.generate(req.getInputs(), req.getPlanDate(), req.getMachine()));
    }
    @PutMapping("/plans/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        service.updatePlanStatus(id, status);
        return Result.ok();
    }
}
