package com.corrugated.erp.modules.stock.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.engine.RollInventoryEngine;
import com.corrugated.erp.modules.stock.entity.PaperRoll;
import com.corrugated.erp.modules.stock.entity.StockTransaction;
import com.corrugated.erp.modules.stock.mapper.PaperRollMapper;
import com.corrugated.erp.modules.stock.mapper.StockTransactionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StockService {
    @Autowired private PaperRollMapper rollMapper;
    @Autowired private StockTransactionMapper txMapper;
    @Autowired private RollInventoryEngine rollEngine;

    public IPage<PaperRoll> pageRolls(Page<PaperRoll> page, Integer isRemnant, String status) {
        return rollMapper.selectPage(page, Wrappers.<PaperRoll>lambdaQuery()
                .eq(isRemnant != null, PaperRoll::getIsRemnant, isRemnant)
                .eq(status != null && !status.isBlank(), PaperRoll::getStatus, status)
                .orderByDesc(PaperRoll::getId));
    }

    public List<PaperRoll> listRolls() { return rollMapper.selectList(null); }

    public List<RollInventoryEngine.RollRecommendation> recommendRemnants(RollInventoryEngine.PickRequest req) {
        return rollEngine.recommendRemnants(req);
    }

    public PaperRoll returnRemnant(Long rollId, java.math.BigDecimal usedLengthM) {
        return rollEngine.returnRemnant(rollId, usedLengthM);
    }

    public PaperRoll receiveRoll(Long paperId, String rollNo, Integer widthMm,
                                 java.math.BigDecimal lengthM, java.math.BigDecimal weightKg,
                                 Long supplierId, String batchNo) {
        return rollEngine.receiveRoll(paperId, rollNo, widthMm, lengthM, weightKg, supplierId, batchNo);
    }

    public Map<String, Object> remnantUtilization() {
        return rollEngine.remnantUtilization();
    }

    public List<StockTransaction> listTransactions(Integer limit) {
        return txMapper.selectList(Wrappers.<StockTransaction>lambdaQuery()
                .orderByDesc(StockTransaction::getId)
                .last(limit == null ? "" : "LIMIT " + limit));
    }
}
