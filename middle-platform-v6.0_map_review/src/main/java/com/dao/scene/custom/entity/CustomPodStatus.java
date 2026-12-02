package com.dao.scene.custom.entity;

import lombok.Data;

@Data
public class CustomPodStatus {
    //code 唯一
    private String code;

    //自定义节点类别
    private CustomType customType = CustomType.PODSTATUS;

    /**
     * 货架状态
     */
    private CustomPodStatusType status;

    /**
     * 货架id
     */
    private Integer podId;

    /**
     * 是否随机，随机则没有podId，不随机指定podId
     */
    private Boolean isRandom = false;

    //是否跳过该步骤
    private Boolean skip = false;

    //备注
    private String remark;
}
