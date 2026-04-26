package com.example.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Configuration
public class RabbitMQConfig {
    @Value("${spring.rabbitmq.host}")
    private String host;

    @Value("${spring.rabbitmq.port}")
    private Integer port;

    @Value("${spring.rabbitmq.username}")
    private String username;

    @Value("${spring.rabbitmq.password}")
    private String password;

    @Value("${spring.rabbitmq.virtual-host}")
    private String virtualHost;

    //1.声明直连交换机exchange_1(最常用,按路由键精准匹配)
    @Bean(value="directExchange1")
    public DirectExchange directExchange1() {
        return new DirectExchange("exchange_1",true,false);
    }

    //1.声明队列queue_1
    @Bean(value = "directQueue1")
    public Queue directQueue1() {
        //a.定义队列的扩展参数
        Map<String,Object> queueArguments = new HashMap<>(8);
        queueArguments.put("x-dead-letter-exchange","test_dlx_exchange");
        queueArguments.put("x-dead-letter-routing-key","test.dlx.routing.key");
        queueArguments.put("x-message-ttl",60000);
        queueArguments.put("x-overflow","reject-publish");
        queueArguments.put("x-max-priority",10);

        //b.Queue 全参构造器，一共5个参数，一个都不少，按顺序传入
        /**
         * Queue 全参构造器参数顺序(必须严格对应)：
         * 1. name          : 队列名称 - queue_1
         * 2. durable       : 是否持久化 - true
         * 3. exclusive     : 是否独占队列 - false
         * 4. autoDelete    : 是否自动删除队列 - false
         * 5. arguments     : 队列的扩展自定义参数 - queueArguments
         */
        return new Queue("queue_1",true,false,false,queueArguments);
    }

    //1.声明绑定关系binding_1
    @Bean(value="directBinding1")
    public Binding directBinding1(Queue directQueue1, DirectExchange directExchange1) {
        //将队列directQueue1绑定到directExchange1交换机,指定路由键key_1
        return BindingBuilder.bind(directQueue1).to(directExchange1).with("key_1");
    }

    //2.声明直连交换机exchange_2(最常用,按路由键精准匹配)
    @Bean(value="directExchange2")
    public DirectExchange directExchange2() {
        return new DirectExchange("exchange_2",true,false);
    }

    //2.声明队列queue_2
    @Bean(value="directQueue2")
    public Queue directQueue2() {
        //a.定义队列的扩展参数
        Map<String,Object> queueArguments = new HashMap<>(8);
        queueArguments.put("x-dead-letter-exchange","test_dlx_exchange");
        queueArguments.put("x-dead-letter-routing-key","test.dlx.routing.key");
        queueArguments.put("x-message-ttl",60000);
        queueArguments.put("x-overflow","reject-publish");
        queueArguments.put("x-max-priority",10);
        return new Queue("queue_2",true,false,false,queueArguments);
    }

    //2.声明绑定关系binding_2
    @Bean(value="directBinding2")
    public Binding directBinding2(Queue directQueue2,DirectExchange directExchange2) {
        //将队列directQueue2绑定到directExchange2交换机,指定路由键key_2
        return BindingBuilder.bind(directQueue2).to(directExchange2).with("key_2");
    }

    //3.声明死信交换机
    @Bean(value="dlxExchange")
    public DirectExchange testDlxExchange() {
        return new DirectExchange("test_dlx_exchange",true,false);
    }
    //3.声明死信队列
    @Bean(value="dlxQueue")
    public Queue testDlxQueue() {
        return new Queue("test_dlx_queue",true,false,false);
    }
    //3.声明死信绑定关系
    @Bean(value="dlxBinding")
    public Binding dlxBinding(Queue dlxQueue,DirectExchange dlxExchange) {
        return BindingBuilder.bind(dlxQueue).to(dlxExchange).with("test.dlx.routing.key");
    }

    @Bean
    public RabbitTemplate getTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        //1.交换机Confirm回调
        //回调参数说明
        //correlationData：消息关联数据，核心是getId()获取消息唯一ID，用于消息追踪
        //ack：boolean类型，true=消息成功投递到交换机；false=消息投递到交换机失败
        //cause：失败原因，只有ack=false时才有值
        rabbitTemplate.setConfirmCallback(((correlationData,ack,cause) -> {
            if (ack) {
                //成功场景:消息已抵达交换机
                log.info("消息成功投递到交换机,消息id:{}",correlationData.getId());
            } else {
                //失败场景:消息未抵达交换机(如:交换机不存在、MQ服务宕机、网络异常)
                log.info("消息投递到交换机失败,消息id:{},原因:{}",correlationData.getId(),cause);
                //这里可以扩展:消息入库重试、发送告警通知、记录失败日志等
            }
        }));

        //2.队列Return回调
        //作用:消息成功投递到交换机，但是无法路由到队列时的回调(核心场景)
        //触发条件:1.publisher-returns=true  2.交换机存在  3.路由键匹配不到队列
        rabbitTemplate.setReturnsCallback(returnedMessage -> {
            log.info("Return回调触发-路由失败:消息成功到交换机,但无法路由到队列,路由失败.");
            log.info("交换机名称:{}",returnedMessage.getExchange());
            log.info("使用的路由键:{}",returnedMessage.getRoutingKey());
            log.info("MQ回复码:{}",returnedMessage.getReplyCode());
            log.info("MQ回复描述:{}",returnedMessage.getReplyText());
            log.info("消息体:{}",new String(returnedMessage.getMessage().getBody()));
            //这里可以扩展:重新投递消息、存储死信消息、发送告警、记录失败日志等
        });
        return rabbitTemplate;
    }
}
