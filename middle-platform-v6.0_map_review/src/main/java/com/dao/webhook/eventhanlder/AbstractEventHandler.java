package com.dao.webhook.eventhanlder;

import com.dao.webhook.entity.BindRelation;

import java.util.List;

public abstract class AbstractEventHandler {
    public abstract List<String> eventHandler(Integer siteId, String topic, String message, BindRelation registerMessage, String taskId, String vehicleCode, String vehicleType, String vehicleModel);
}
