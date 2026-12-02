package com.dao.entity.sortWall;


import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/**
 * @author Mireille
 * @date 2025 09
 */
@Data
@Document(collection = "DaoDispatchWalls")
public class DispatchWall {

    private Integer siteId; // 所属siteId;
    private String areaCode; // 所属区域编码
    @Id
    private String id;
    private String name;
//    private Point3D location;     // 墙整体位置
    private Dimension3D dimension; // 墙整体尺寸
    private List<Slot> slots;

    private int columns; // 横向格子数
    private int rows;    // 纵向格子数

    private String stationId; // 所属站点ID
    private String stopLocationId; // 所属站点的停止位置ID

    private long createTime; // 创建时间
    private long updateTime; // 更新时间
    private String createBy; // 创建人
    private String updateBy; // 更新人

}
