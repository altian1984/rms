package com.dao.entity.load;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.geometry.Dimension;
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
@Document(collection = "DaoLoadSpecification")
@Component("LoadSpecification")
public class LoadSpecification {

    @Id
    @Program(code = "id",name = "id",desc = "载具规格唯一id")
    private String id;

    private Integer siteId;

    @Program(code = "loadTypeCode",name = "loadTypeCode",desc = "载具类型")
    private String loadTypeCode;

    @Transient
    @Program(code = "loadTypeName",name = "loadTypeName",desc = "载具类型名称")
    private String loadTypeName;

    @Program(code = "code",name = "code",desc = "载具规格code")
    private String code;

    @Program(code = "name",name = "name",desc = "载具规格名称")
    private String name;

    private String key;

    private Dimension dimension;

    @Program(code = "length",name = "length",desc = "载具长度",type = ProgramConstant.INTEGER)
    private int length;

    @Program(code = "width",name = "width",desc = "载具宽度",type = ProgramConstant.INTEGER)
    private int width;

    @Program(code = "height",name = "height",desc = "载具高度",type = ProgramConstant.INTEGER)
    private int height;

    @Program(code = "radius",name = "radius",desc = "载具旋转半径",type = ProgramConstant.INTEGER)
    private Integer radius;

    @Program(code = "color",name = "color",desc = "载具颜色")
    private String color;

    @Program(code = "template",name = "template",desc = "载具规格模版")
    private String template;

    private Boolean emptyVehicleRun = false;

    private List<String> lengthVehicleModels;

    private List<String> widthVehicleModels;

    private Map<String,Object> additional;

    private String icon;

    private String icon3D;

}
