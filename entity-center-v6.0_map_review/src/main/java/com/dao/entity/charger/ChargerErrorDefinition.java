package com.dao.entity.charger;

import com.dao.entity.common.BaseEntity;
import com.dao.entity.error.ErrorLevel;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;

/**
 * 充电桩故障定义
 *
 * @author wallen
 * @date 2022/8/31 15:20
 */
@Data
@Document(collection = "DaoChargerErrorDefinition")
public class ChargerErrorDefinition extends BaseEntity implements Serializable {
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
     * 故障码
     */
    private String errorCode;
    /**
     * 故障等级
     */
    private ErrorLevel level;
    /**
     * 故障描述
     */
    private String description;
    /**
     * adapter的类型
     */
    private String adapterType;
}
