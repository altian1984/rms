package com.dao.entity.vehicle;

import com.dao.entity.common.BaseEntity;
import com.dao.entity.geometry.Dimension;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 小车工装模型
 *
 * @author wallen
 * @date 2024/5/9 14:24
 */
@Data
@Document(collection = "DaoVehicleToolingModel")
public class VehicleToolingModel extends BaseEntity {
    @Id
    private String id;
    /**
     * 区域Id
     */
    private Integer siteId;
    /**
     * 编码
     */
    private String code;
    /**
     * 名称
     */
    private String name;
    /**
     * 尺寸
     */
    private Dimension dimension;
}
