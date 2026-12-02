package com.dao.entity.load;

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
@Document(collection = "DaoLoad")
@Component("Load")
public class Load extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @Program(code = "id",name = "id",desc = "载具唯一id")
    private String id;

    @Program(code = "siteId",name = "siteId",desc = "区域id",type = ProgramConstant.INTEGER)
    private Integer siteId;

    //载具code
    @Program(code = "loadCode",name = "loadCode",desc = "载具code")
    private String loadCode;

    //载具名称
    @Program(code = "name",name = "name",desc = "载具名称")
    private String name;

    //载具角度
    @Program(code = "angle",name = "angle",desc = "载具角度",type = ProgramConstant.INTEGER)
    private Integer angle;

    //是否可用
    @Program(code = "disabled",name = "disabled",desc = "载具是否可用",type = ProgramConstant.BOOLEAN)
    private Boolean disabled = false;

    //载具规格code
    @Program(code = "loadSpecificationCode",name = "loadSpecificationCode",desc = "载具规格code")
    private String loadSpecificationCode;
    //内存存储用

    @Transient
    @Program(code = "loadSpecificationCode",name = "loadSpecificationCode",desc = "载具规格name")
    private String loadSpecificationName;//loadTypeCode

    @Transient
    @Program(code = "type",name = "type",desc = "载具类型code")
    private String type;//loadTypeCode

    @Transient
    @Program(code = "type",name = "type",desc = "载具类型code")
    private String typeName;//loadTypeCode

    //载具点位
    //private Integer locationId;
    @Program(code = "locationId",name = "locationId",desc = "载具所在储位的点位")
    private String locationId;
    //载具所在货位  地面货位、货架货位、载具上
    @Program(code = "storageUniqueId",name = "storageUniqueId",desc = "载具所在储位id")
    private String storageUniqueId;

    private String areaCode;

    private Integer x;

    private Integer y;

    //分组 当前载具属于哪个分组(value-组code)
    @Program(code = "groups",name = "groups",desc = "载具所属资源组",type = ProgramConstant.LIST)
    private List<String> groups;
    //分组 当前载具属于哪个分组（前端用）
    private List<String> groupNames;
    @Transient
    private long upTime;
    //显示当前载具所在的 资源组
//    @Transient
//    private List<ResourceGroup> resourceGroups;

    //载具模版
    @Program(code = "template",name = "template",desc = "载具模版")
    private String template;

    //满载率
    @Program(code = "fullEfficiency",name = "fullEfficiency",desc = "满载率",type = ProgramConstant.INTEGER)
    private Float fullEfficiency;

    //额外信息
    @Program(code = "additional",name = "additional",desc = "载具额外信息",type = ProgramConstant.MAP)
    private Map<String,String> additional;

}