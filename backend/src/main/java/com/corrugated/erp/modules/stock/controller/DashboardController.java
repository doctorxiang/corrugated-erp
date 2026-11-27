package com.corrugated.erp.modules.stock.controller;

import com.corrugated.erp.common.Result;
import com.corrugated.erp.modules.base.mapper.BasePaperMapper;
import com.corrugated.erp.modules.base.mapper.BaseProductMapper;
import com.corrugated.erp.modules.production.mapper.ProductionPlanMapper;
import com.corrugated.erp.modules.sales.mapper.SaleOrderMapper;
import com.corrugated.erp.modules.stock.mapper.PaperRollMapper;
import com.corrugated.erp.modules.stock.service.StockService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {
    @Autowired private SaleOrderMapper saleOrderMapper;
    @Autowired private ProductionPlanMapper planMapper;
    @Autowired private BasePaperMapper paperMapper;
    @Autowired private BaseProductMapper productMapper;
    @Autowired private PaperRollMapper rollMapper;
    @Autowired private StockService stockService;

    @GetMapping("/stats")
    public Result<?> stats() {
        Map<String, Object> data = new HashMap<>();
        data.put("saleOrders", saleOrderMapper.selectCount(null));
        data.put("productionPlans", planMapper.selectCount(null));
        data.put("paperTypes", paperMapper.selectCount(null));
        data.put("products", productMapper.selectCount(null));
        data.put("paperRolls", rollMapper.selectCount(null));

        // 在库余卷数
        Long remnantRolls = rollMapper.selectCount(Wrappers.<com.corrugated.erp.modules.stock.entity.PaperRoll>lambdaQuery()
                .eq(com.corrugated.erp.modules.stock.entity.PaperRoll::getIsRemnant, 1));
        data.put("remnantRolls", remnantRolls);
        // 余料利用率
        data.putAll(stockService.remnantUtilization());
        return Result.ok(data);
    }
}
