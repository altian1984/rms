package com.dao.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/23
 */
@Data
@AllArgsConstructor
public class QueueDeclareDTO {

    private String queueName;

    /**
     * 绑定的exchangeName
     */
    private String exchangeName;

    /**
     * 路由键
     */
    private String routingKey;

    /**
     * 持久化
     */
    private Boolean durable = true;

    /**
     * 排外性
     */
    private Boolean excluseive = false;

    /**
     * 自动删除
     */
    private Boolean autoDelete = false;

    /**
     * 参数
     */
    private Map<String, Object> arguments;

    public QueueDeclareDTO(){}

    public QueueDeclareDTO(String queueName, String exchangeName){
        this.queueName = queueName;
        this.exchangeName = exchangeName;
        this.routingKey = queueName;
    }

    public QueueDeclareDTO(String queueName, String exchangeName, Map<String,Object> arguments){
        this.queueName = queueName;
        this.exchangeName = exchangeName;
        this.routingKey = queueName;
        this.arguments = arguments;
    }

    public QueueDeclareDTO(String queueName, String exchangeName, String routingKey){
        this.queueName = queueName;
        this.exchangeName = exchangeName;
        this.routingKey = routingKey;
    }

    /**
     *
     * @param queueName 队列名称
     * @param exchangeName 交换机名称
     * @param routingKey 路由键
     * @param messageTimeOut 消息过期时间
     */
    public QueueDeclareDTO(String queueName, String exchangeName, String routingKey, Integer messageTimeOut){
        this.queueName = queueName;
        this.exchangeName = exchangeName;
        this.routingKey = routingKey;
        this.arguments = new HashMap<>(1);
        arguments.put("x-message-ttl", messageTimeOut);
    }

    /**
     *
     * @param queueName 队列名称
     * @param messageTimeOut 消息过期时间
     */
    public QueueDeclareDTO(String queueName, Integer messageTimeOut){
        this.queueName = queueName;
        this.exchangeName = "amq.topic";
        this.routingKey = queueName;
        this.arguments = new HashMap<>(1);
        arguments.put("x-message-ttl", messageTimeOut);
    }

    /**
     *
     * @param queueName 队列名称
     * @param messageTimeOut routingKey
     * @param messageTimeOut 消息过期时间
     */
    public QueueDeclareDTO(String queueName, String routingKey, Integer messageTimeOut){
        this.queueName = queueName;
        this.exchangeName = "amq.topic";
        this.routingKey = routingKey;
        this.arguments = new HashMap<>(1);
        arguments.put("x-message-ttl", messageTimeOut);
    }
}
