package com.example.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

/*
 * 自定义消息实体类(需实现 Serializable 接口支持序列化)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserMessage {
    //序列化版本号，避免反序列化异常
    //private static final long serialVersionUID = 1L;

    private Long id;         //消息ID
    private String username; //用户名
    private String content;  //消息内容

    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone="GMT+8")
    private Date sendTime;   //发送时间
}
