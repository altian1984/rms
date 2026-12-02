package com.dao.entity.storage;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoStorage")
@Component("Storage")
public class Storage extends BaseEntity {
    @Id
    @Program(code = "id",name = "id",desc = "储位唯一id")
    private String id;//siteId + logicId + locationId
    @Program(code = "code",name = "code",desc = "储位code")
    private String code;//唯一码
    @Program(code = "scanCode",name = "scanCode",desc = "储位扫描码")
    private String scanCode;//扫描码-适配器/小车/前端用
    @Program(code = "interActiveCode",name = "interActiveCode",desc = "储位交互码")
    private String interActiveCode;//机器码-交互用
    @Program(code = "landWayCode",name = "landWayCode",desc = "巷道号")
    private String landWayCode;//巷道号 前端用
    @Program(code = "tunnelCode",name = "tunnelCode",desc = "排号")
    private String tunnelCode;//排号 前端用
    @Program(code = "name",name = "name",desc = "储位名称")
    private String name;
    @Program(code = "storageModel",name = "storageModel",desc = "储位模型code")
    private String storageModel;//模型code
    @Program(code = "siteId",name = "siteId",desc = "区域id",type = ProgramConstant.INTEGER)
    private Integer siteId;
    @Transient
    @Program(code = "model",name = "model",desc = "储位模型",type = ProgramConstant.OBJECT)
    private StorageModel model;//储位模型
    @Program(code = "storageType",name = "storageType",desc = "储位类型")
    private String storageType;//储位类型
    @Transient
    private String storageTypeName;//储位类型
    //private Integer locationId;//取货点位
    @Program(code = "locationId",name = "locationId",desc = "储位地图点位")
    private String locationId;
    private String areaCode;
    @Program(code = "groundClearance",name = "groundClearance",desc = "储位离地高度",type = ProgramConstant.INTEGER)
    private Integer groundClearance = 0;//离地高度
    //分组 当前储位属于哪个分组
    @Program(code = "groups",name = "groups",desc = "储位所属资源组",type = ProgramConstant.LIST)
    private List<String> groups;
    @Program(code = "disabled",name = "disabled",desc = "是否禁用",type = ProgramConstant.BOOLEAN)
    private Boolean disabled = false;//是否禁用
    //分组 当前储位属于哪个分组(前端用)
    private List<String> groupNames;

    private Integer offsetX;

    private Integer offsetY;

    private Integer level;

    //车头角度
    @Program(code = "vehicleAngle",name = "vehicleAngle",desc = "小车到达储位车头角度",type = ProgramConstant.INTEGER)
    private Integer vehicleAngle;
    @Program(code = "storageAngle",name = "storageAngle",desc = "储位与储位点位角度",type = ProgramConstant.INTEGER)
    private Integer storageAngle;

    private Integer fetchOffset = 0;
    @Program(code = "additionInfo",name = "additionInfo",desc = "储位附加信息",type = ProgramConstant.MAP)
    private Map<String,Object> additionInfo;


}
