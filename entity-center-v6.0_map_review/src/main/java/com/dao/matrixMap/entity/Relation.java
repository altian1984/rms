package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author：wangrifeng
 * @date: 2020/3/20
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Relation implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "relationId",name = "relationId",desc = "路线id")
    private String relationId;

    //起始点
    @Program(code = "source",name = "source",desc = "路线起始点id",type = ProgramConstant.INTEGER)
    private String source;

    //目标点
    @Program(code = "target",name = "target",desc = "路线终点id",type = ProgramConstant.INTEGER)
    private String target;

    //前进方式，line-直线，bezier-曲线等
    @Program(code = "type",name = "type",desc = "前进方式，line-直线，bezier-曲线等")
    private String type;

    //物理角度
    @Program(code = "angle",name = "angle",desc = "路线基于地图目标角度",type = ProgramConstant.INTEGER)
    private Integer angle;

    //导航角度
    @Program(code = "nangle",name = "nangle",desc = "路线目标导航角度",type = ProgramConstant.INTEGER)
    private Integer nangle;

    //起点物理角度
    @Program(code = "sourceAngle",name = "sourceAngle",desc = "路线基于地图起始角度",type = ProgramConstant.INTEGER)
    private Integer sourceAngle;

    //起始点角度偏差范围
    @Program(code = "angleDeviation",name = "angleDeviation",desc = "路线起始导航角度",type = ProgramConstant.INTEGER)
    private Integer angleDeviation;

    @Program(code = "cost",name = "cost",desc = "路线成本",type = ProgramConstant.INTEGER)
    private Integer cost;

    @Program(code = "distance",name = "distance",desc = "路线距离",type = ProgramConstant.INTEGER)
    private Integer distance;

    private List<Map<String,Integer>> controlPoints;

    private List<Map<String,Integer>> ncontrolPoints;

    @Program(code = "additional",name = "additional",desc = "路线附加信息",type = ProgramConstant.MAP)
    private Map<String, Object> additional;//品牌特有点位属性

    private Boolean disabled = false;

}
