package com.corrugated.erp.engine;

import com.corrugated.erp.modules.base.entity.BaseProduct;
import com.corrugated.erp.modules.base.mapper.BaseProductMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/**
 * 排产优化：瓦楞机换一次单（换楞型、换纸、换幅宽）就要停机调机，也会产生
 * 换单损耗，所以排单顺序直接影响成本。
 *
 * 做法是给每个任务算一个规格指纹（楞型|层数|幅宽），先按指纹聚类，
 * 簇内按交期和数量排，再用最近邻贪心把簇串起来，尽量让相邻单子的切换代价最小。
 * 返回结果里同时给出原始顺序的换单次数和损耗，方便对比优化收益。
 */
@Slf4j
@Component
public class SchedulingEngine {

    @Autowired private BaseProductMapper productMapper;

    /** 单次换单固定损耗（米） */
    private static final BigDecimal CHANGEOVER_WASTE_M = new BigDecimal("120");
    /** 基础开机损耗（米） */
    private static final BigDecimal BASE_WASTE_M = new BigDecimal("50");

    @Data
    public static class TaskInput {
        private Long saleOrderItemId;
        private Long productId;
        /** 生产数量 m² */
        private BigDecimal quantity;
        /** 交期，越小越优先 */
        private LocalDate deliveryDate;
        /** 幅宽mm（可选，从产品带出） */
        private Integer widthMm;
    }

    @Data
    public static class ScheduledTask {
        private int seq;
        private Long saleOrderItemId;
        private Long productId;
        private String flute;
        private Integer ply;
        private BigDecimal quantity;
        private boolean changeover;
        private BigDecimal estimateWasteM;
    }

    @Data
    public static class ScheduleResult {
        private List<ScheduledTask> tasks;
        private int totalChangeovers;
        private BigDecimal totalWasteM;
        private int originalChangeovers;
        private BigDecimal originalWasteM;
        private BigDecimal savedWasteM;
        private BigDecimal savedPercent;
        private String algorithm;
    }

    public ScheduleResult optimize(List<TaskInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            ScheduleResult empty = new ScheduleResult();
            empty.setTasks(new ArrayList<>());
            empty.setAlgorithm("cluster-greedy");
            return empty;
        }

        // 补充产品信息，构造带规格的任务
        List<EnrichedTask> enriched = new ArrayList<>();
        for (TaskInput in : inputs) {
            BaseProduct p = productMapper.selectById(in.getProductId());
            if (p == null) continue;
            EnrichedTask t = new EnrichedTask();
            t.input = in;
            t.flute = p.getFlute();
            t.ply = p.getPly();
            t.width = in.getWidthMm() != null ? in.getWidthMm() : deriveWidth(p);
            enriched.add(t);
        }

        // 原始顺序的换单/损耗（基准）
        int originalChangeovers = countChangeovers(enriched);
        BigDecimal originalWaste = BASE_WASTE_M.add(CHANGEOVER_WASTE_M.multiply(new BigDecimal(originalChangeovers)));

        // === 聚类 ===
        Map<String, List<EnrichedTask>> clusters = new LinkedHashMap<>();
        for (EnrichedTask t : enriched) {
            clusters.computeIfAbsent(t.fingerprint(), k -> new ArrayList<>()).add(t);
        }
        // 簇内按交期、再按数量降序
        for (List<EnrichedTask> group : clusters.values()) {
            group.sort(Comparator
                    .comparing((EnrichedTask t) -> t.input.getDeliveryDate() == null ? LocalDate.MAX : t.input.getDeliveryDate())
                    .thenComparing(t -> t.input.getQuantity(), Comparator.reverseOrder()));
        }

        // === 簇间最近邻贪心连接 ===
        List<EnrichedTask> ordered = orderClusters(clusters);

        // === 逐单标记换单、计算损耗 ===
        List<ScheduledTask> scheduled = new ArrayList<>();
        int changeovers = 0;
        BigDecimal totalWaste = BASE_WASTE_M;
        String prevFp = null;
        for (int i = 0; i < ordered.size(); i++) {
            EnrichedTask t = ordered.get(i);
            ScheduledTask st = new ScheduledTask();
            st.setSeq(i + 1);
            st.setSaleOrderItemId(t.input.getSaleOrderItemId());
            st.setProductId(t.input.getProductId());
            st.setFlute(t.flute);
            st.setPly(t.ply);
            st.setQuantity(t.input.getQuantity());
            boolean isChange = prevFp != null && !prevFp.equals(t.fingerprint());
            st.setChangeover(isChange);
            BigDecimal waste = new BigDecimal("8").multiply(t.input.getQuantity())
                    .divide(new BigDecimal("1000"), 2, RoundingMode.HALF_UP); // 数量相关损耗
            if (isChange) {
                waste = waste.add(CHANGEOVER_WASTE_M);
                changeovers++;
            }
            st.setEstimateWasteM(waste);
            totalWaste = totalWaste.add(waste);
            scheduled.add(st);
            prevFp = t.fingerprint();
        }

        ScheduleResult result = new ScheduleResult();
        result.setTasks(scheduled);
        result.setTotalChangeovers(changeovers);
        result.setTotalWasteM(totalWaste.setScale(2, RoundingMode.HALF_UP));
        result.setOriginalChangeovers(originalChangeovers);
        result.setOriginalWasteM(originalWaste.setScale(2, RoundingMode.HALF_UP));
        BigDecimal saved = originalWaste.subtract(totalWaste).setScale(2, RoundingMode.HALF_UP);
        if (saved.compareTo(BigDecimal.ZERO) < 0) saved = BigDecimal.ZERO;
        result.setSavedWasteM(saved);
        if (originalWaste.compareTo(BigDecimal.ZERO) > 0) {
            result.setSavedPercent(saved.divide(originalWaste, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100")).setScale(1, RoundingMode.HALF_UP));
        } else {
            result.setSavedPercent(BigDecimal.ZERO);
        }
        result.setAlgorithm("聚类+换单感知贪心 (cluster + changeover-aware greedy)");

        log.info("排产优化完成: {}单, 换单 {}→{}, 损耗 {}→{}m, 节省 {}m ({}%)",
                scheduled.size(), originalChangeovers, changeovers, originalWaste, totalWaste, saved, result.getSavedPercent());
        return result;
    }

    /** 簇间最近邻排序：每次选与当前指纹最接近的簇 */
    private List<EnrichedTask> orderClusters(Map<String, List<EnrichedTask>> clusters) {
        List<EnrichedTask> result = new ArrayList<>();
        List<Map.Entry<String, List<EnrichedTask>>> remaining = new ArrayList<>(clusters.entrySet());
        String currentFp = null;
        while (!remaining.isEmpty()) {
            int bestIdx = 0;
            if (currentFp != null) {
                double bestDist = Double.MAX_VALUE;
                for (int i = 0; i < remaining.size(); i++) {
                    double d = fingerprintDistance(currentFp, remaining.get(i).getKey());
                    if (d < bestDist) { bestDist = d; bestIdx = i; }
                }
            }
            Map.Entry<String, List<EnrichedTask>> chosen = remaining.remove(bestIdx);
            result.addAll(chosen.getValue());
            currentFp = chosen.getKey();
        }
        return result;
    }

    /** 指纹距离：楞型不同代价高，幅宽差异按比例计 */
    private double fingerprintDistance(String a, String b) {
        String[] pa = a.split("\\|");
        String[] pb = b.split("\\|");
        double dist = 0;
        if (!pa[0].equals(pb[0])) dist += 10;      // 楞型切换代价最大
        if (!pa[1].equals(pb[1])) dist += 5;       // 层数切换
        try {
            int wa = Integer.parseInt(pa[2]);
            int wb = Integer.parseInt(pb[2]);
            dist += Math.abs(wa - wb) / 100.0;     // 幅宽差异
        } catch (Exception ignored) {}
        return dist;
    }

    private int countChangeovers(List<EnrichedTask> tasks) {
        int c = 0;
        String prev = null;
        for (EnrichedTask t : tasks) {
            if (prev != null && !prev.equals(t.fingerprint())) c++;
            prev = t.fingerprint();
        }
        return c;
    }

    private Integer deriveWidth(BaseProduct p) {
        // 纸板宽度默认 2500，纸箱用展开宽度近似
        if (p.getWidthMm() != null) return p.getWidthMm();
        return 2500;
    }

    /** 内部 enriched task */
    private static class EnrichedTask {
        TaskInput input;
        String flute;
        Integer ply;
        Integer width;
        String fingerprint() {
            return flute + "|" + ply + "|" + width;
        }
    }
}
