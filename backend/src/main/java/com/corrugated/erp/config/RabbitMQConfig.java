package com.corrugated.erp.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置
 * 定义ERP业务事件交换机与队列：销售订单、生产排程、库存变动
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "erp.topic.exchange";

    public static final String QUEUE_SALE_ORDER = "erp.sale.order.queue";
    public static final String QUEUE_PRODUCTION = "erp.production.queue";
    public static final String QUEUE_STOCK = "erp.stock.queue";

    public static final String RK_SALE_CREATED = "erp.sale.created";
    public static final String RK_PRODUCTION_PLANNED = "erp.production.planned";
    public static final String RK_STOCK_CHANGED = "erp.stock.changed";

    @Bean
    public TopicExchange erpExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue saleOrderQueue() {
        return new Queue(QUEUE_SALE_ORDER, true);
    }

    @Bean
    public Queue productionQueue() {
        return new Queue(QUEUE_PRODUCTION, true);
    }

    @Bean
    public Queue stockQueue() {
        return new Queue(QUEUE_STOCK, true);
    }

    @Bean
    public Binding bindSale() {
        return BindingBuilder.bind(saleOrderQueue()).to(erpExchange()).with("erp.sale.*");
    }

    @Bean
    public Binding bindProduction() {
        return BindingBuilder.bind(productionQueue()).to(erpExchange()).with("erp.production.*");
    }

    @Bean
    public Binding bindStock() {
        return BindingBuilder.bind(stockQueue()).to(erpExchange()).with("erp.stock.*");
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }
}
