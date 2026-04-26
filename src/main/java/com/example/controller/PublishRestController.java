package com.example.controller;

import com.example.entity.UserMessage;
import com.example.service.SenderService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;

@RestController
public class PublishRestController {
    @Autowired
    private SenderService senderService;

    //Spring默认的JSON工具
    @Autowired
    private ObjectMapper objectMapper;

    @GetMapping(path={"/publish"})
    public void publish() {
        String data = "hello";
        senderService.publish1(data);
    }

    @GetMapping(path={"/sendUserMessage"})
    public void sendUserMessage() throws JsonProcessingException {
        UserMessage userMessage = new UserMessage(1L, "zhangsan", "这是一条自定义实体类消息", new Date());
        //将实体类序列化为JSON字符串（关键：避免二进制序列化）
        String jsonMessage = objectMapper.writeValueAsString(userMessage);
        senderService.publish2(jsonMessage);
    }
}
