package com.dao.matrixMap.entity;


import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.common.BaseEntity;
import com.mongodb.BasicDBObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.*;


/**
 * @author：wangrifeng
 * @date: 2020/3/20
 * 地图
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoMatrixMap")
@Component("VehicleMap")
public class MatrixMap extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Program(code = "id",name = "id",desc = "地图唯一id")
    private String id;

    @Program(code = "name",name = "name",desc = "地图名称")
    private String name;

    @Program(code = "desc",name = "desc",desc = "地图描述")
    private String desc;

    @Program(code = "siteId",name = "siteId",desc = "区域id",type = ProgramConstant.INTEGER)
    private Integer siteId;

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

    //cell集合
    @Program(code = "cellMap",name = "cellMap",desc = "cell数组",type = ProgramConstant.MAP)
    private Map<String, Cell> cellMap;

    /**
     * 路线
     */
    private Map<String, Scope> scopeMap;

    /**
     * 路线
     */
    @Transient
    private Map<String, ScopeInfo> routeMap;

    private String locationIdPrefix;

    private BasicDBObject transform;

    private Boolean readOnly;

    private String matrixModelCode;

    private LocalDateTime localUpdateTime = LocalDateTime.now();

    private Map<String,Object> additional;
}