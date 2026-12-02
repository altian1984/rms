package com.dao.webhook.entity;

import lombok.Data;

@Data
public class MappingRelation {
    private String id;

    /**
     * url
     */
    private String address;

    /**
     * 绑定队列
     */
    private String topic;

    /**
     * filters
     */
    private String filter;
}
