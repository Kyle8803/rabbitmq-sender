package com.example.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
public class SenderService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    //初始化时设置回调(@PostConstruct确保Bean初始化完成后执行)
    @PostConstruct
    public void initProducerCallback() {

    }

    /**
     * 发送字符串消息
     * @param businessContent 业务消息内容
     * @return
     */
    public String publish1(String businessContent) {
        log.info("SenderService#publish1,businessContent={}",businessContent);
        String exchange = "exchange_1";
        String routingKey = "key_1";
        //1.生成唯一消息id,用于关联回调结果(追踪单个消息的投递状态)
        String messageUniqueId = "MSG_" + UUID.randomUUID();

        //2.构造完整消息体(携带唯一标识 + 业务内容)
        String fullMessage = String.format("{\"messageUniqueId\":\"%s\",\"businessContent\":\"%s\"}",messageUniqueId,businessContent);

        //3.构造CorrelationData(携带相同唯一标识，方便生产者 Confirm 回调追踪)
        CorrelationData correlationData = new CorrelationData(messageUniqueId);

        //4.发送消息
        rabbitTemplate.convertAndSend(exchange,routingKey,fullMessage,
                //自定义消息属性
                message -> {
                    MessageProperties messageProperties = message.getMessageProperties();
                    //放入UUID
                    messageProperties.setMessageId(messageUniqueId);
                    return message;
                },
                correlationData);

        log.info("生产者发送幂等性消息成功，消息唯一标识:{},消息内容:{}",messageUniqueId,fullMessage);
        return messageUniqueId;
    }

    public String publish2(String data) {
        log.info("SenderService#publish2,data={}",data);
        String exchange = "exchange_2";
        String routingKey = "key_2";
        //生成唯一消息id,用于关联回调结果(追踪单个消息的投递状态)
        String messageId = UUID.randomUUID().toString();
        CorrelationData correlationData = new CorrelationData(messageId);

        //RabbitTemplate.java#public void convertAndSend(String exchange,String routingKey,Object object,@Nullable CorrelationData correlationData) throws AmqpException;
        rabbitTemplate.convertAndSend(exchange,routingKey,data,
                //自定义消息属性
                message -> {
                    MessageProperties messageProperties = message.getMessageProperties();
                    //放入UUID
                    messageProperties.setMessageId(messageId);
                    return message;
                },
                correlationData);
        return data;
    }
}
