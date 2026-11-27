package com.corrugated.erp.modules.stock.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.Result;
import com.corrugated.erp.engine.RollInventoryEngine;
import com.corrugated.erp.modules.stock.entity.PaperRoll;
import com.corrugated.erp.modules.stock.service.StockService;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/stock")
public class StockController {
    @Autowired private StockService service;

    @GetMapping("/rolls")
    public Result<?> pageRolls(@RequestParam(defaultValue = "1") int page,
                               @RequestParam(defaultValue = "20") int size,
                               @RequestParam(required = false) Integer isRemnant,
                               @RequestParam(required = false) String status) {
        return Result.ok(service.pageRolls(new Page<>(page, size), isRemnant, status));
    }
    @GetMapping("/rolls/all")
    public Result<?> listRolls() { return Result.ok(service.listRolls()); }

    @PostMapping("/recommend")
    public Result<?> recommend(@RequestBody RollInventoryEngine.PickRequest req) {
        return Result.ok(service.recommendRemnants(req));
    }

    @Data
    public static class ReturnReq {
        private Long rollId;
        private BigDecimal usedLengthM;
    }
    @PostMapping("/return-remnant")
    public Result<?> returnRemnant(@RequestBody ReturnReq req) {
        return Result.ok(service.returnRemnant(req.getRollId(), req.getUsedLengthM()));
    }

    @Data
    public static class ReceiveReq {
        private Long paperId;
        private String rollNo;
        private Integer widthMm;
        private BigDecimal lengthM;
        private BigDecimal weightKg;
        private Long supplierId;
        private String batchNo;
    }
    @PostMapping("/receive")
    public Result<?> receive(@RequestBody ReceiveReq req) {
        return Result.ok(service.receiveRoll(req.getPaperId(), req.getRollNo(), req.getWidthMm(),
                req.getLengthM(), req.getWeightKg(), req.getSupplierId(), req.getBatchNo()));
    }

    @GetMapping("/utilization")
    public Result<?> utilization() { return Result.ok(service.remnantUtilization()); }

    @GetMapping("/transactions")
    public Result<?> transactions(@RequestParam(defaultValue = "50") Integer limit) {
        return Result.ok(service.listTransactions(limit));
    }
}
