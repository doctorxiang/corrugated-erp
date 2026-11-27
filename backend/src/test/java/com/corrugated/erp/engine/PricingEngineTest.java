package com.corrugated.erp.engine;

import com.corrugated.erp.modules.base.entity.BasePaper;
import com.corrugated.erp.modules.base.entity.BaseProduct;
import com.corrugated.erp.modules.base.entity.PricingRule;
import com.corrugated.erp.modules.base.mapper.BasePaperMapper;
import com.corrugated.erp.modules.base.mapper.BaseProductMapper;
import com.corrugated.erp.modules.base.mapper.PricingRuleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 计价引擎单元测试
 */
class PricingEngineTest {

    @Mock private BasePaperMapper paperMapper;
    @Mock private PricingRuleMapper ruleMapper;
    @Mock private BaseProductMapper productMapper;
    @InjectMocks private PricingEngine engine;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // 产品：B楞3层 面180/芯110/里140
        BaseProduct product = new BaseProduct();
        product.setId(1L);
        product.setFlute("B");
        product.setPly(3);
        product.setFaceGrammage(new BigDecimal("180"));
        product.setCoreGrammage(new BigDecimal("110"));
        product.setLinerGrammage(new BigDecimal("140"));
        when(productMapper.selectById(1L)).thenReturn(product);

        // 计价规则：B楞系数1.38 损耗5% 加工费0.28
        PricingRule rule = new PricingRule();
        rule.setFlute("B"); rule.setPly(3);
        rule.setFluteCoefficient(new BigDecimal("1.3800"));
        rule.setWasteRate(new BigDecimal("0.0500"));
        rule.setProcessingFeeM2(new BigDecimal("0.2800"));
        rule.setPrintFeePerColor(new BigDecimal("0.0500"));
        when(ruleMapper.selectOne(any())).thenReturn(rule);

        // 原纸吨价
        when(paperMapper.selectList(any(LambdaQueryWrapper.class))).thenAnswer(inv -> {
            return Arrays.asList(mockPaper("face", 180, "4200"),
                    mockPaper("liner", 140, "3200"), mockPaper("core", 110, "3000"));
        });
    }

    private BasePaper mockPaper(String type, int g, String price) {
        BasePaper p = new BasePaper();
        p.setPaperType(type);
        p.setGrammage(new BigDecimal(g));
        p.setUnitPriceTon(new BigDecimal(price));
        p.setStatus(1);
        return p;
    }

    @Test
    void testCalculateGrammage() {
        PricingEngine.PriceRequest req = new PricingEngine.PriceRequest();
        req.setProductId(1L);
        PricingEngine.PriceResult r = engine.calculate(req);
        // 平方米克重 = 180 + 140 + 110×1.38×2 = 320 + 303.6 = 623.6
        assertEquals(0, new BigDecimal("623.60").compareTo(r.getGrammagePerM2()),
                "平方米克重计算错误");
    }

    @Test
    void testPriceConsistency() {
        PricingEngine.PriceRequest req = new PricingEngine.PriceRequest();
        req.setProductId(1L);
        req.setPrintColors(0);
        req.setProfitRate(new BigDecimal("0.15"));
        PricingEngine.PriceResult r = engine.calculate(req);
        // 吨价与平方价换算关系：pricePerTon ≈ pricePerM2 / grammagePerM2 × 1e6
        BigDecimal expectedTon = r.getPricePerM2()
                .divide(r.getGrammagePerM2(), 4, BigDecimal.ROUND_HALF_UP)
                .multiply(new BigDecimal("1000000"));
        assertTrue(r.getPricePerTon().subtract(expectedTon).abs().compareTo(new BigDecimal("1")) < 0,
                "吨价与平方价换算不一致");
    }

    @Test
    void testProfitRateEffect() {
        PricingEngine.PriceRequest req1 = new PricingEngine.PriceRequest();
        req1.setProductId(1L); req1.setProfitRate(new BigDecimal("0.10"));
        PricingEngine.PriceRequest req2 = new PricingEngine.PriceRequest();
        req2.setProductId(1L); req2.setProfitRate(new BigDecimal("0.30"));
        PricingEngine.PriceResult r1 = engine.calculate(req1);
        PricingEngine.PriceResult r2 = engine.calculate(req2);
        assertTrue(r2.getPricePerM2().compareTo(r1.getPricePerM2()) > 0,
                "毛利率越高报价应越高");
    }
}
