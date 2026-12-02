package com.dao.webhook.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.bson.types.ObjectId;

@Data
@AllArgsConstructor
public class WebHookMessage{

    private String msgId;

    private long timeStamp;

    private Object data;

    public WebHookMessage(Object data){
        this.msgId = ObjectId.get().toHexString();
        this.timeStamp = System.currentTimeMillis();
        this.data = data;
    }
}
