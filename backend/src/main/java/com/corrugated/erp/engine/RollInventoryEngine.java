package com.corrugated.erp.engine;

import com.corrugated.erp.common.BusinessException;
import com.corrugated.erp.modules.stock.entity.PaperRoll;
import com.corrugated.erp.modules.stock.entity.StockTransaction;
import com.corrugated.erp.modules.stock.mapper.PaperRollMapper;
import com.corrugated.erp.modules.stock.mapper.StockTransactionMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 原纸卷与余料管理。换单和修边会留下不少余卷，不追踪就只能当废料处理。
 *
 * 主要做三件事：领纸时按幅宽和剩余长度推荐可复用的余卷；生产结束后把
 * 剩余长度回填成余卷重新入库；统计余料占总余量的比例。
 */
@Slf4j
@Component
public class RollInventoryEngine {

    @Autowired private PaperRollMapper rollMapper;
    @Autowired private StockTransactionMapper stockMapper;

    /** 领纸请求 */
    @Data
    public static class PickRequest {
        private Long paperId;
        private Integer widthMm;
        /** 需要长度(米) */
        private BigDecimal needLengthM;
    }

    /** 余卷推荐结果 */
    @Data
    public static class RollRecommendation {
        private Long rollId;
        private String rollNo;
        private BigDecimal remainLengthM;
        private Integer widthMm;
        private BigDecimal widthMatchScore; // 幅宽匹配度 0~1
        private boolean lengthSufficient;
        private String suggestion;
    }

    /**
     * 余卷匹配：优先推荐幅宽一致、长度足够的余卷
     */
    public List<RollRecommendation> recommendRemnants(PickRequest req) {
        List<PaperRoll> remnants = rollMapper.selectList(Wrappers.<PaperRoll>lambdaQuery()
                .eq(PaperRoll::getIsRemnant, 1)
                .eq(PaperRoll::getStatus, "in_stock")
                .eq(PaperRoll::getPaperId, req.getPaperId())
                .gt(PaperRoll::getRemainLengthM, 0));
        if (remnants == null) return new ArrayList<>();

        List<RollRecommendation> recommendations = remnants.stream().map(roll -> {
            RollRecommendation r = new RollRecommendation();
            r.setRollId(roll.getId());
            r.setRollNo(roll.getRollNo());
            r.setRemainLengthM(roll.getRemainLengthM());
            r.setWidthMm(roll.getWidthMm());
            BigDecimal score = BigDecimal.ONE.subtract(
                    new BigDecimal(Math.abs(roll.getWidthMm() - req.getWidthMm()))
                            .divide(new BigDecimal(Math.max(roll.getWidthMm(), req.getWidthMm())), 4, RoundingMode.HALF_UP));
            if (score.compareTo(BigDecimal.ZERO) < 0) score = BigDecimal.ZERO;
            r.setWidthMatchScore(score.setScale(4, RoundingMode.HALF_UP));
            boolean sufficient = roll.getRemainLengthM().compareTo(
                    req.getNeedLengthM() == null ? BigDecimal.ZERO : req.getNeedLengthM()) >= 0;
            r.setLengthSufficient(sufficient);
            r.setSuggestion(sufficient ? "可直接使用" : "需拼接使用");
            return r;
        }).collect(Collectors.toList());

        // 排序：长度够用优先，其次幅宽匹配度
        recommendations.sort(Comparator
                .comparing(RollRecommendation::isLengthSufficient, Comparator.reverseOrder())
                .thenComparing(RollRecommendation::getWidthMatchScore, Comparator.reverseOrder()));
        log.info("余卷匹配: paper={} 需求={}m, 推荐{}个余卷", req.getPaperId(), req.getNeedLengthM(), recommendations.size());
        return recommendations;
    }

    /**
     * 余卷回转：生产完成后，把剩余长度回填为余卷
     *
     * @param rollId 原卷ID
     * @param usedLengthM 本次消耗长度(米)
     * @return 回转后的余卷
     */
    public PaperRoll returnRemnant(Long rollId, BigDecimal usedLengthM) {
        PaperRoll roll = rollMapper.selectById(rollId);
        if (roll == null) throw new BusinessException("原纸卷不存在: " + rollId);
        BigDecimal newRemain = roll.getRemainLengthM().subtract(usedLengthM);
        if (newRemain.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("消耗长度超过剩余长度: 卷" + roll.getRollNo());
        }

        roll.setRemainLengthM(newRemain.setScale(2, RoundingMode.HALF_UP));
        // 剩余长度 > 30米 且 < 原长30% → 标记为余卷
        boolean isRemnant = newRemain.compareTo(new BigDecimal("30")) > 0
                && newRemain.compareTo(roll.getFullLengthM().multiply(new BigDecimal("0.3"))) < 0;
        if (isRemnant) {
            roll.setIsRemnant(1);
            roll.setLocation("余料区");
        }
        if (newRemain.compareTo(BigDecimal.ZERO) == 0) {
            roll.setStatus("used");
        } else {
            roll.setStatus("in_stock");
        }
        rollMapper.updateById(roll);

        // 记库存流水
        StockTransaction tx = new StockTransaction();
        tx.setBizType("production_out");
        tx.setBizNo(roll.getRollNo());
        tx.setPaperId(roll.getPaperId());
        tx.setRollId(roll.getId());
        tx.setQuantity(usedLengthM.negate());
        tx.setUnit("m");
        tx.setAfterQty(newRemain);
        tx.setRemark(isRemnant ? "生产领用，余量回转" : "生产领用");
        tx.setCreateTime(LocalDateTime.now());
        stockMapper.insert(tx);

        log.info("余卷回转: 卷{} 消耗{}m 剩余{}m 是否余卷={}", roll.getRollNo(), usedLengthM, newRemain, isRemnant);
        return roll;
    }

    /** 新增原纸卷（采购入库） */
    public PaperRoll receiveRoll(Long paperId, String rollNo, Integer widthMm,
                                 BigDecimal lengthM, BigDecimal weightKg, Long supplierId, String batchNo) {
        PaperRoll roll = new PaperRoll();
        roll.setRollNo(rollNo);
        roll.setPaperId(paperId);
        roll.setSupplierId(supplierId);
        roll.setBatchNo(batchNo);
        roll.setWidthMm(widthMm);
        roll.setFullLengthM(lengthM);
        roll.setRemainLengthM(lengthM);
        roll.setWeightKg(weightKg);
        roll.setIsRemnant(0);
        roll.setLocation("A区");
        roll.setStatus("in_stock");
        roll.setInTime(LocalDateTime.now());
        rollMapper.insert(roll);

        StockTransaction tx = new StockTransaction();
        tx.setBizType("purchase_in");
        tx.setBizNo(rollNo);
        tx.setPaperId(paperId);
        tx.setRollId(roll.getId());
        tx.setQuantity(weightKg.divide(new BigDecimal("1000"), 3, RoundingMode.HALF_UP));
        tx.setUnit("ton");
        tx.setAfterQty(weightKg.divide(new BigDecimal("1000"), 3, RoundingMode.HALF_UP));
        tx.setRemark("采购入库");
        tx.setCreateTime(LocalDateTime.now());
        stockMapper.insert(tx);
        return roll;
    }

    /** 余料利用率统计 */
    public Map<String, Object> remnantUtilization() {
        List<PaperRoll> all = rollMapper.selectList(null);
        if (all == null) all = new ArrayList<>();
        int totalRolls = all.size();
        int remnantRolls = (int) all.stream().filter(r -> r.getIsRemnant() != null && r.getIsRemnant() == 1).count();
        BigDecimal remnantLength = all.stream()
                .filter(r -> r.getIsRemnant() != null && r.getIsRemnant() == 1)
                .map(r -> r.getRemainLengthM() == null ? BigDecimal.ZERO : r.getRemainLengthM())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRemain = all.stream()
                .map(r -> r.getRemainLengthM() == null ? BigDecimal.ZERO : r.getRemainLengthM())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ratio = totalRemain.compareTo(BigDecimal.ZERO) > 0
                ? remnantLength.divide(totalRemain, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRolls", totalRolls);
        stats.put("remnantRolls", remnantRolls);
        stats.put("remnantLengthM", remnantLength.setScale(2, RoundingMode.HALF_UP));
        stats.put("totalRemainLengthM", totalRemain.setScale(2, RoundingMode.HALF_UP));
        stats.put("remnantRatio", ratio);
        return stats;
    }
}
