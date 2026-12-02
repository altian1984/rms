package com.dao.matrixMap.entity.logic;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.lock.Point;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author：wangrifeng
 * @date: 2020/5/6
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LogicLocation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * key-mapId
     */
    @Program(code = "doors",name = "doors",desc = "door数组,电梯门路线",type = ProgramConstant.LIST)
    private Map<String,DoorPath> doors;

    @Program(code = "floorNumber",name = "floorNumber",desc = "真实楼层号",type = ProgramConstant.INTEGER)
    private Integer     floorNumber;
    /**
     * 自动门区域点位
     */
    @Program(code = "areaPoints", name = "areaPoints", desc = "自动门区域点位", type = ProgramConstant.LIST)
    private List<Point> areaPoints;
}
