package com.corrugated.erp.engine;

import com.corrugated.erp.modules.base.entity.BaseProduct;
import com.corrugated.erp.modules.base.mapper.BaseProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * 排产优化单元测试
 */
class SchedulingEngineTest {

    @Mock private BaseProductMapper productMapper;
    @InjectMocks private SchedulingEngine engine;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(productMapper.selectById(1L)).thenReturn(product("B", 3));
        when(productMapper.selectById(2L)).thenReturn(product("B", 3)); // 同规格
        when(productMapper.selectById(3L)).thenReturn(product("BC", 5)); // 不同规格
    }

    private BaseProduct product(String flute, int ply) {
        BaseProduct p = new BaseProduct();
        p.setFlute(flute); p.setPly(ply);
        return p;
    }

    private SchedulingEngine.TaskInput input(long itemId, long productId, String qty) {
        SchedulingEngine.TaskInput t = new SchedulingEngine.TaskInput();
        t.setSaleOrderItemId(itemId);
        t.setProductId(productId);
        t.setQuantity(new BigDecimal(qty));
        t.setDeliveryDate(LocalDate.of(2026, 11, 30));
        return t;
    }

    @Test
    void testClusteringReducesChangeovers() {
        // 输入顺序：B, BC, B（交替，原始2次换单）
        List<SchedulingEngine.TaskInput> inputs = Arrays.asList(
                input(1, 1, "1000"), input(2, 3, "2000"), input(3, 2, "1500"));
        SchedulingEngine.ScheduleResult r = engine.optimize(inputs);
        // 聚类后：B,B,BC（仅1次换单）
        assertEquals(1, r.getTotalChangeovers(), "聚类后应只剩1次换单");
        assertEquals(3, r.getTasks().size());
        assertEquals(1, r.getTasks().get(0).getSeq());
    }

    @Test
    void testSameFluteNoChangeover() {
        List<SchedulingEngine.TaskInput> inputs = Arrays.asList(
                input(1, 1, "1000"), input(2, 2, "1500"));
        SchedulingEngine.ScheduleResult r = engine.optimize(inputs);
        assertEquals(0, r.getTotalChangeovers(), "相同规格应无换单");
    }

    @Test
    void testEmptyInput() {
        SchedulingEngine.ScheduleResult r = engine.optimize(java.util.Collections.emptyList());
        assertNotNull(r);
        assertTrue(r.getTasks().isEmpty());
    }
}
