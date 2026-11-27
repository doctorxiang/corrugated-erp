package com.corrugated.erp.engine;

import com.corrugated.erp.common.BusinessException;
import com.corrugated.erp.modules.base.entity.BasePaper;
import com.corrugated.erp.modules.base.entity.BaseProduct;
import com.corrugated.erp.modules.base.entity.PricingRule;
import com.corrugated.erp.modules.base.mapper.BasePaperMapper;
import com.corrugated.erp.modules.base.mapper.BaseProductMapper;
import com.corrugated.erp.modules.base.mapper.PricingRuleMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 规格计价：按楞型、层数、各层克重推算平方米克重，再叠加原纸成本、损耗、
 * 加工与印刷费用算出售价，同时给出吨价和单个价的换算结果。
 *
 * 平方米克重 = 面纸 + 里纸 + 芯纸 × 楞型系数 × 瓦楞层数
 * 原纸成本   = Σ(各层克重 × 对应吨价) / 1e6
 * 含损耗成本 = 原纸成本 / (1 - 损耗率)
 * 报价       = (含损耗成本 + 加工费 + 印刷费) × (1 + 毛利率)
 */
@Slf4j
@Component
public class PricingEngine {

    @Autowired private BasePaperMapper paperMapper;
    @Autowired private PricingRuleMapper ruleMapper;
    @Autowired private BaseProductMapper productMapper;

    private static final int SCALE = 4;
    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    /** 计价请求 */
    @Data
    public static class PriceRequest {
        private Long productId;
        /** m2 / ton / pcs */
        private String priceType;
        private Integer printColors;
        /** 毛利率，如 0.15 表示15%，为空时用默认 */
        private BigDecimal profitRate;
    }

    /** 计价结果（含明细，便于前端透明展示） */
    @Data
    public static class PriceResult {
        private String flute;
        private Integer ply;
        private BigDecimal grammagePerM2;   // 平方米克重
        private BigDecimal paperCostM2;      // 原纸成本/m²
        private BigDecimal wasteRate;        // 损耗率
        private BigDecimal costWithWasteM2;  // 含损耗成本/m²
        private BigDecimal processingFeeM2;  // 加工费/m²
        private BigDecimal printFeeM2;       // 印刷费/m²
        private BigDecimal profitRate;       // 毛利率
        private BigDecimal pricePerM2;       // 最终报价/m²
        private BigDecimal pricePerTon;      // 折算吨价
        private BigDecimal pricePerPcs;      // 折算单个价(需尺寸)
        private BigDecimal perPcsAreaM2;     // 单个面积m²
    }

    public PriceResult calculate(PriceRequest req) {
        BaseProduct product = getProduct(req.getProductId());
        PricingRule rule = getRule(product.getFlute(), product.getPly());

        // 芯纸按楞型系数折算成等效克重，3 层纸板有 2 层瓦楞，5 层有 4 层
        int corrugationLayers = product.getPly() - 1; // 3层=2层瓦楞, 5层=4层
        BigDecimal coreContribution = product.getCoreGrammage()
                .multiply(rule.getFluteCoefficient())
                .multiply(new BigDecimal(corrugationLayers));
        BigDecimal grammagePerM2 = product.getFaceGrammage()
                .add(product.getLinerGrammage())
                .add(coreContribution)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal paperCostM2 = calcPaperCost(product, grammagePerM2, coreContribution, rule, corrugationLayers);

        // 损耗按比例摊回去，不是简单乘 (1 + 损耗率)
        BigDecimal wasteRate = rule.getWasteRate();
        BigDecimal costWithWasteM2 = paperCostM2.divide(BigDecimal.ONE.subtract(wasteRate), SCALE, RoundingMode.HALF_UP);

        BigDecimal processingFee = rule.getProcessingFeeM2();
        int colors = req.getPrintColors() == null ? (product.getPrintColors() == null ? 0 : product.getPrintColors()) : req.getPrintColors();
        BigDecimal printFee = rule.getPrintFeePerColor().multiply(new BigDecimal(colors));

        BigDecimal profitRate = req.getProfitRate() == null ? new BigDecimal("0.15") : req.getProfitRate();
        BigDecimal pricePerM2 = costWithWasteM2
                .add(processingFee)
                .add(printFee)
                .multiply(BigDecimal.ONE.add(profitRate))
                .setScale(SCALE, RoundingMode.HALF_UP);

        BigDecimal pricePerTon = pricePerM2.divide(grammagePerM2, SCALE, RoundingMode.HALF_UP)
                .multiply(ONE_MILLION).setScale(2, RoundingMode.HALF_UP);

        BigDecimal pricePerPcs = null;
        BigDecimal perPcsArea = null;
        if (product.getLengthMm() != null && product.getWidthMm() != null) {
            BigDecimal lenM = new BigDecimal(product.getLengthMm()).divide(new BigDecimal("1000"), 6, RoundingMode.HALF_UP);
            BigDecimal widM = new BigDecimal(product.getWidthMm()).divide(new BigDecimal("1000"), 6, RoundingMode.HALF_UP);
            // 展开面积≈(长+宽)×2×高 + 摇盖余量，简化为 (长+宽)×2×(高+宽/2)
            BigDecimal hM = product.getHeightMm() == null ? BigDecimal.ONE :
                    new BigDecimal(product.getHeightMm()).divide(new BigDecimal("1000"), 6, RoundingMode.HALF_UP);
            perPcsArea = lenM.add(widM).multiply(new BigDecimal("2"))
                    .multiply(hM.add(widM.divide(new BigDecimal("2"), 6, RoundingMode.HALF_UP)))
                    .setScale(6, RoundingMode.HALF_UP);
            pricePerPcs = pricePerM2.multiply(perPcsArea).setScale(4, RoundingMode.HALF_UP);
        }

        PriceResult result = new PriceResult();
        result.setFlute(product.getFlute());
        result.setPly(product.getPly());
        result.setGrammagePerM2(grammagePerM2);
        result.setPaperCostM2(paperCostM2.setScale(SCALE, RoundingMode.HALF_UP));
        result.setWasteRate(wasteRate);
        result.setCostWithWasteM2(costWithWasteM2);
        result.setProcessingFeeM2(processingFee);
        result.setPrintFeeM2(printFee);
        result.setProfitRate(profitRate);
        result.setPricePerM2(pricePerM2);
        result.setPricePerTon(pricePerTon);
        result.setPricePerPcs(pricePerPcs);
        result.setPerPcsAreaM2(perPcsArea);

        log.info("计价完成 product={} {}层{}楞 克重={}g/m² 报价={}元/m² 吨价={}元/吨",
                product.getProductCode(), product.getPly(), product.getFlute(), grammagePerM2, pricePerM2, pricePerTon);
        return result;
    }

    /**
     * 计算原纸成本/m²：按面/芯/里纸对应的吨价加权
     */
    private BigDecimal calcPaperCost(BaseProduct p, BigDecimal grammagePerM2,
                                     BigDecimal coreContribution, PricingRule rule, int corrugationLayers) {
        // 面纸吨价
        BigDecimal facePrice = tonPriceByType("face", p.getFaceGrammage());
        BigDecimal linerPrice = tonPriceByType("liner", p.getLinerGrammage());
        BigDecimal corePrice = tonPriceByType("core", p.getCoreGrammage());

        BigDecimal faceCost = p.getFaceGrammage().multiply(facePrice).divide(ONE_MILLION, SCALE, RoundingMode.HALF_UP);
        BigDecimal linerCost = p.getLinerGrammage().multiply(linerPrice).divide(ONE_MILLION, SCALE, RoundingMode.HALF_UP);
        // 芯纸成本用楞型系数放大后的等效克重
        BigDecimal coreCost = coreContribution.multiply(corePrice).divide(ONE_MILLION, SCALE, RoundingMode.HALF_UP);
        return faceCost.add(linerCost).add(coreCost);
    }

    /**
     * 按纸张类型取参考吨价：取该类型、克重最接近的原纸品类均价
     */
    private BigDecimal tonPriceByType(String type, BigDecimal grammage) {
        List<BasePaper> papers = paperMapper.selectList(Wrappers.<BasePaper>lambdaQuery()
                .eq(BasePaper::getPaperType, type)
                .eq(BasePaper::getStatus, 1));
        if (papers == null || papers.isEmpty()) {
            // 兜底价
            return new BigDecimal("3500");
        }
        // 找克重最接近的
        BasePaper best = papers.stream()
                .min((a, b) -> a.getGrammage().subtract(grammage).abs()
                        .compareTo(b.getGrammage().subtract(grammage).abs()))
                .orElse(papers.get(0));
        return best.getUnitPriceTon();
    }

    private BaseProduct getProduct(Long productId) {
        BaseProduct p = productMapper.selectById(productId);
        if (p == null) throw new BusinessException("产品不存在: " + productId);
        return p;
    }

    private PricingRule getRule(String flute, Integer ply) {
        PricingRule rule = ruleMapper.selectOne(Wrappers.<PricingRule>lambdaQuery()
                .eq(PricingRule::getFlute, flute)
                .eq(PricingRule::getPly, ply));
        if (rule == null) throw new BusinessException("未找到计价规则: " + flute + "/" + ply + "层");
        return rule;
    }
}
