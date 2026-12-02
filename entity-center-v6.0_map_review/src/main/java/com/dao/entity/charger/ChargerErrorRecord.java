package com.dao.entity.charger;

import com.dao.entity.common.BaseEntity;
import com.dao.entity.error.ErrorLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 充电桩错误信息记录
 *
 * @author wallen
 * @date 2022/8/31
 */
@Data
@Document(collection = "DaoChargerErrorRecord")
@NoArgsConstructor
@AllArgsConstructor
public class ChargerErrorRecord extends BaseEntity {
    @Id
    private String id;

    private Integer siteId;
    private String chargerId;
    /**
     * 错误名称
     */
    private String errorName;
    /**
     * 错误码
     */
    private String errorCode;
    /**
     * 错误级别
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
    /**
     * 重复错误次数
     */
    private Integer count = 1;
}
