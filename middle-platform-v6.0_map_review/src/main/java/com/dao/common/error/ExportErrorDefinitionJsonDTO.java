package com.dao.common.error;


import lombok.Data;

/**
 * @author zhuyc
 * @description:
 * @date 2019-08-26 16:20
 */
@Data
public class ExportErrorDefinitionJsonDTO {

    /**
     * 故障名称
     */
    private String errorName;

    /**
     * 故障码
     */
    private String errorCode;

    /**
     * 故障类型
     */
    private String errorType;

    /**
     * 故障等级
     */
    private Integer level;

    /**
     * 故障附加数据1
     */
    private String preDataDefinition;

    /**
     * 故障附加数据2
     */
    private String curDataDefinition;

    /**
     * 故障描述
     */
    private String description;

    /**
     * 自恢复
     */
    private Boolean autoRecover;

    /**
     * 额外信息
     */
    private String additionalContent;

    /**
     * vehicle类型
     */
    private String vehicleType;
}
