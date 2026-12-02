package com.dao.entity.error;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.Map;

/**
 * Created by Theo Zhang on 2019/5/30.
 */
@Data
@Document(collection = "DaoErrorDefinition")
@Component("ErrorDefinition")
public class ErrorDefinition extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 故障定义id
     */
    @Id
    private String id;

    /**
     * 故障名称
     */
    private String errorName;

    /**
     * 故障名称翻译
     */
    @Transient
    private String errorNameTranslation;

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
    private ErrorLevel level;

    /**
     * 故障附加数据
     */
    private String errDataDefinition;

    /**
     * 故障描述
     */
    private String description;

    /**
     * 自恢复
     */
    private Boolean autoRecover;

    /**
     * 规格
     */
    private String              vehicleModel;
    /**
     * 适配器
     */
    private String              adapterType;
    /**
     * 适配器类型名称（前段显示）
     */
    private String              adapterTypeName;
    /**
     * adapter的类型
     */
    private Map<String, String> additionalInfo;

    @Transient
    private Map<String, String> additionalInfoTranslation;

}
