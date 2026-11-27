package com.corrugated.erp.engine;

import com.corrugated.erp.modules.stock.entity.PaperRoll;
import com.corrugated.erp.modules.stock.mapper.PaperRollMapper;
import com.corrugated.erp.modules.stock.mapper.StockTransactionMapper;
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
import static org.mockito.Mockito.*;

/**
 * 余卷与余料管理单元测试
 */
class RollInventoryEngineTest {

    @Mock private PaperRollMapper rollMapper;
    @Mock private StockTransactionMapper stockMapper;
    @InjectMocks private RollInventoryEngine engine;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testRemnantReturn() {
        PaperRoll roll = new PaperRoll();
        roll.setId(1L);
        roll.setRollNo("R001");
        roll.setPaperId(1L);
        roll.setFullLengthM(new BigDecimal("3000"));
        roll.setRemainLengthM(new BigDecimal("3000"));
        when(rollMapper.selectById(1L)).thenReturn(roll);

        // 消耗2800m，剩余200m（<30%且>30m → 应判定为余卷）
        PaperRoll result = engine.returnRemnant(1L, new BigDecimal("2800"));
        assertEquals(0, new BigDecimal("200").compareTo(result.getRemainLengthM()));
        assertEquals(1, result.getIsRemnant(), "应标记为余卷");
        assertEquals("余料区", result.getLocation());
        verify(rollMapper).updateById(roll);
        verify(stockMapper).insert(any());
    }

    @Test
    void testFullUsage() {
        PaperRoll roll = new PaperRoll();
        roll.setId(2L);
        roll.setRollNo("R002");
        roll.setFullLengthM(new BigDecimal("3000"));
        roll.setRemainLengthM(new BigDecimal("3000"));
        when(rollMapper.selectById(2L)).thenReturn(roll);
        PaperRoll result = engine.returnRemnant(2L, new BigDecimal("3000"));
        assertEquals("used", result.getStatus(), "用完应为used状态");
    }

    @Test
    void testOverConsumptionThrows() {
        PaperRoll roll = new PaperRoll();
        roll.setId(3L);
        roll.setFullLengthM(new BigDecimal("3000"));
        roll.setRemainLengthM(new BigDecimal("500"));
        when(rollMapper.selectById(3L)).thenReturn(roll);
        assertThrows(com.corrugated.erp.common.BusinessException.class,
                () -> engine.returnRemnant(3L, new BigDecimal("800")));
    }

    @Test
    void testRemnantRecommendation() {
        PaperRoll remnant = new PaperRoll();
        remnant.setId(4L);
        remnant.setRollNo("R-余料");
        remnant.setPaperId(1L);
        remnant.setWidthMm(2500);
        remnant.setRemainLengthM(new BigDecimal("420"));
        remnant.setIsRemnant(1);
        remnant.setStatus("in_stock");
        when(rollMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Arrays.asList(remnant));

        RollInventoryEngine.PickRequest req = new RollInventoryEngine.PickRequest();
        req.setPaperId(1L); req.setWidthMm(2500); req.setNeedLengthM(new BigDecimal("300"));
        var recs = engine.recommendRemnants(req);
        assertEquals(1, recs.size());
        assertTrue(recs.get(0).isLengthSufficient());
        assertEquals(0, new BigDecimal("1.0000").compareTo(recs.get(0).getWidthMatchScore()));
    }
}
