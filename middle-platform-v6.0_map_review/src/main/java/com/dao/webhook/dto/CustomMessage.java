package com.dao.webhook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomMessage {
    //推送的消息名称
    private String name;
    //推送的消息内容
    private Object body;
}
