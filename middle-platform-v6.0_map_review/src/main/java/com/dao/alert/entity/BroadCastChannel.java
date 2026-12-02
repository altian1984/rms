package com.dao.alert.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author qianl
 * @description: 小车及任务警告 广播配置信息
 * @date 2021-12-7
 */
@Data
@Document(collection = "DaoBroadCastChannel")
@CompoundIndexes(
        {
                @CompoundIndex(name = "broadCastChannelIndexs", def = "{siteId : 1}")
        })
public class BroadCastChannel implements Serializable {

    @Id
    private String id;
    //区域id
    private Integer siteId;
    //广播名称
    private String name;
    //播报类型 增量,全量
    private BroadCastType broadCastType;
    //播报方式 钉钉 email 等
    private BroadCastPattern broadCastPattern;
    //播报的周期 cron表达式
    private String cron;
    //播报的周期 秒
    private long cycle;
    //是否 延时播报
    private BroadCastTiming broadCastTiming;
    //延时播报时间
    private long timeOut;
    //是否开启
    private Boolean isOpen;
    //钉钉群消息发送  关联api地址
    private String webhook;
    //钉钉群消息发送  关联sign
    private String sign;
    //语种
    private String languageType;
    //内容类型
    private ContentType contentType;
    //是否可订阅
    private Boolean isSubscribe;
    //无信息是否推送
    private Boolean pushWithoutAlert = false;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    //上次触发推送时间
    private long triggerTime;

}

