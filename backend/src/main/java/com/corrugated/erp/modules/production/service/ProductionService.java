package com.corrugated.erp.modules.production.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.common.BusinessException;
import com.corrugated.erp.config.RabbitMQConfig;
import com.corrugated.erp.engine.SchedulingEngine;
import com.corrugated.erp.modules.production.entity.ProductionPlan;
import com.corrugated.erp.modules.production.entity.ProductionTask;
import com.corrugated.erp.modules.production.mapper.ProductionPlanMapper;
import com.corrugated.erp.modules.production.mapper.ProductionTaskMapper;
import com.corrugated.erp.modules.sales.entity.SaleOrderItem;
import com.corrugated.erp.modules.sales.mapper.SaleOrderItemMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
public class ProductionService {
    @Autowired private ProductionPlanMapper planMapper;
    @Autowired private ProductionTaskMapper taskMapper;
    @Autowired private SaleOrderItemMapper itemMapper;
    @Autowired private SchedulingEngine schedulingEngine;
    @Autowired private RabbitTemplate rabbitTemplate;

    public IPage<ProductionPlan> page(Page<ProductionPlan> page) {
        return planMapper.selectPage(page, Wrappers.<ProductionPlan>lambdaQuery().orderByDesc(ProductionPlan::getId));
    }

    public List<ProductionTask> getTasks(Long planId) {
        return taskMapper.selectList(Wrappers.<ProductionTask>lambdaQuery()
                .eq(ProductionTask::getPlanId, planId)
                .orderByAsc(ProductionTask::getSeq));
    }

    /**
     * 预览排产：不落库，仅调用引擎返回优化结果供前端对比
     */
    public SchedulingEngine.ScheduleResult preview(List<SchedulingEngine.TaskInput> inputs) {
        return schedulingEngine.optimize(inputs);
    }

    /**
     * 生成排程：调用排产引擎优化后落库，并发送MQ事件
     */
    @Transactional
    public ProductionPlan generate(List<SchedulingEngine.TaskInput> inputs, LocalDate planDate, String machine) {
        SchedulingEngine.ScheduleResult result = schedulingEngine.optimize(inputs);

        ProductionPlan plan = new ProductionPlan();
        plan.setPlanNo("PP" + System.currentTimeMillis());
        plan.setPlanDate(planDate == null ? LocalDate.now() : planDate);
        plan.setMachine(machine == null ? "瓦楞机1线" : machine);
        plan.setStatus("planned");
        plan.setTotalChangeovers(result.getTotalChangeovers());
        plan.setEstimatedWasteM(result.getTotalWasteM());
        plan.setAlgorithm(result.getAlgorithm());
        plan.setCreateTime(java.time.LocalDateTime.now());
        planMapper.insert(plan);

        if (result.getTasks() != null) {
            for (SchedulingEngine.ScheduledTask st : result.getTasks()) {
                ProductionTask task = new ProductionTask();
                task.setPlanId(plan.getId());
                task.setSeq(st.getSeq());
                task.setSaleOrderItemId(st.getSaleOrderItemId());
                task.setProductId(st.getProductId());
                task.setFlute(st.getFlute());
                task.setQuantity(st.getQuantity());
                task.setEstimateWasteM(st.getEstimateWasteM());
                task.setChangeover(st.isChangeover() ? 1 : 0);
                task.setStatus("pending");
                taskMapper.insert(task);
            }
        }

        Map<String, Object> event = new HashMap<>();
        event.put("planId", plan.getId());
        event.put("planNo", plan.getPlanNo());
        event.put("changeovers", result.getTotalChangeovers());
        event.put("wasteM", result.getTotalWasteM());
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.RK_PRODUCTION_PLANNED, event);
        log.info("排程生成并发送事件: {}", plan.getPlanNo());
        return plan;
    }

    public void updatePlanStatus(Long id, String status) {
        ProductionPlan plan = planMapper.selectById(id);
        if (plan == null) throw new BusinessException("排程不存在");
        plan.setStatus(status);
        planMapper.updateById(plan);
    }
}
