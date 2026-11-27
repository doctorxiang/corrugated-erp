package com.corrugated.erp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 业务事件消费者。目前只落日志，后面要接站内通知、看板刷新、
 * 库存预警这些，都从这里加。
 */
@Slf4j
@Component
public class EventConsumer {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_SALE_ORDER)
    public void onSaleOrder(Map<String, Object> event) {
        log.info("[MQ] 销售订单事件: {}", event);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PRODUCTION)
    public void onProduction(Map<String, Object> event) {
        log.info("[MQ] 生产排程事件: {}", event);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_STOCK)
    public void onStock(Map<String, Object> event) {
        log.info("[MQ] 库存变动事件: {}", event);
    }
}
