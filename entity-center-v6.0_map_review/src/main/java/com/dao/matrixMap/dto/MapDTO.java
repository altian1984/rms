package com.dao.matrixMap.dto;

import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.mongodb.BasicDBObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * @author wrf
 * @description:修改地图信息
 * @date 2021/03/22
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MapDTO {

    private Integer siteId;

    private String id;

    private String name;

    private String description;

    private Boolean activeFlag;

    /**
     * 总地图
     */
    private String layoutId;

    /**
     * 区域code
     */
    private String areaCode;

    //生成此数据当时的编辑器的版本
    private String eVer;

    //地图格式版本
    private String mVer;

    private Integer autoGenCellIdStart;

    private String locationIdPrefix;

    private BasicDBObject transform;

    private Boolean readOnly;

    private LocalDateTime localUpdateTime = LocalDateTime.now();

    private Map<String,Object> additional;

    public MapDTO(MatrixMap matrixMap){
        this.siteId = matrixMap.getSiteId();
        this.id = matrixMap.getId();
        this.name = matrixMap.getName();
        this.description = matrixMap.getDesc();
        this.layoutId = matrixMap.getLayoutId();
        this.areaCode = matrixMap.getAreaCode();
        this.eVer = matrixMap.getEVer();
        this.mVer = matrixMap.getMVer();
        this.autoGenCellIdStart = matrixMap.getAutoGenCellIdStart();
        this.locationIdPrefix = matrixMap.getLocationIdPrefix();
        this.transform = matrixMap.getTransform();
        this.readOnly = matrixMap.getReadOnly();
        this.localUpdateTime = matrixMap.getLocalUpdateTime();
        this.additional = matrixMap.getAdditional();
    }

    public MapDTO(Layout layout){
        this.siteId = layout.getSiteId();
        this.id = layout.getId();
        this.name = layout.getName();
        this.activeFlag = layout.getActiveFlag();
        this.additional = layout.getAdditional();
    }
}
