package com.dao.dto.base.vda5050;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:36 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NodePosition implements Serializable {

    private static final long serialVersionUID = 1L;
    @Program(code = "x",name = "x",desc = "地图点位x坐标",type = ProgramConstant.INTEGER)
    Float x;
    @Program(code = "y",name = "y",desc = "地图点位y坐标",type = ProgramConstant.INTEGER)
    Float y;
    @Program(code = "nx",name = "nx",desc = "地图点位导航x坐标",type = ProgramConstant.INTEGER)
    Float nX;
    @Program(code = "ny",name = "ny",desc = "地图点位导航y坐标",type = ProgramConstant.INTEGER)
    Float nY;
    @Transient
    Float theta;
    @Transient
    Float allowedDeviationXY;
    @Transient
    Float allowedDeviationTheta;
    @Program(code = "locationId",name = "locationId",desc = "地图点位")
    String locationId;
    @Program(code = "naviId",name = "naviId",desc = "点位导航码")
    String naviId;
    @Program(code = "mapId",name = "mapId",desc = "地图id")
    String mapId;
    @Transient
    @Program(code = "mapDescription",name = "mapDescription",desc = "地图描述")
    String mapDescription;
}
