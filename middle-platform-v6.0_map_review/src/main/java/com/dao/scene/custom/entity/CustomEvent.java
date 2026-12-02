package com.dao.scene.custom.entity;

import lombok.Data;

@Data
public class CustomEvent {

    //code 唯一
    private String code;

    //自定义节点类别
    private CustomType customType = CustomType.EVENT;

    //事件topic
    private String topic;

    //事件key
    private String routeKey;

    //发送内容
    private String payLoad;

    //等待时间
    private Long waitTime = 0L;

    //是否跳过该步骤
    private Boolean skip = false;

    //备注
    private String remark;

}
