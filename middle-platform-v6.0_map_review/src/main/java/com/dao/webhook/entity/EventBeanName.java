package com.dao.webhook.entity;

import com.dao.webhook.eventhanlder.AbstractEventHandler;
import lombok.Data;

@Data
public class EventBeanName {
    private String name;

    private String code;

    private String topic;

    private String desc;

    private AbstractEventHandler abstractEventHandler;
}
