package com.dao.matrixMap.entity;


import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.Map;

@Data
@Program(code = "cell",name = "cell",desc = "点位详情",type = ProgramConstant.OBJECT)
public class Cell implements Serializable {

    private static final long serialVersionUID = 1L;

//    private String pId;

    @Program(code = "locationId",name = "locationId",desc = "地图点位")
    private String locationId;

    @Program(code = "id",name = "id",desc = "点位id")
    private String id; //自增1,2,3,4

    @Program(code = "naviId",name = "naviId",desc = "点位导航码")
    private String naviId;// AP1, 1001

    @Program(code = "x",name = "x",desc = "地图点位x坐标",type = ProgramConstant.INTEGER)
    private Integer x;// 物理x坐标单位mm

    @Program(code = "y",name = "y",desc = "地图点位y坐标",type = ProgramConstant.INTEGER)
    private Integer y;// 物理y坐标单位mm

    @Program(code = "nx",name = "nx",desc = "地图点位导航x坐标",type = ProgramConstant.INTEGER)
    private Integer nx;// 导航x坐标单位mm

    @Program(code = "ny",name = "ny",desc = "地图点位导航y坐标",type = ProgramConstant.INTEGER)
    private Integer ny;// 导航y坐标单位mm

    private Integer direction;//小车停车角度

    @Transient
    @Program(code = "areaCode",name = "areaCode",desc = "地图区域",type = ProgramConstant.INTEGER)
    private String areaCode;//

    @Program(code = "additional",name = "additional",desc = "点位附加信息",type = ProgramConstant.MAP)
    private Map<String, Object> additional;//品牌特有点位属性

    private Boolean disabled = false;

    public Cell cloneCell(){
        Cell cell = new Cell();
        cell.setX(this.x);
        cell.setY(this.y);
        cell.setAreaCode(this.areaCode);
        return cell;
    }
}
