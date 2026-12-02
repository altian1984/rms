package com.dao.matrixMap.entity.logic;

import com.dao.common.Program;
import com.dao.common.ProgramConstant;
import com.dao.entity.lock.Point;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 自动门
 *
 * @author Wallen
 * @date 2024/11/27 16:56
 */
@Data
@Program(code = "automaticDoor", name = "automaticDoor", desc = "自动门", type = ProgramConstant.OBJECT)
public class AutomaticDoor implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "name", name = "name", desc = "自动门名称")
    private String name;

    @Program(code = "code", name = "code", desc = "自动门code")
    private String code;

    /**
     * 自动门区域点位
     */
    @Program(code = "areaPoints", name = "areaPoints", desc = "自动门区域点位", type = ProgramConstant.LIST)
    private List<Point> areaPoints;

    /**
     * 自动门关联多个逻辑区的线路,key：mapId
     */
    @Program(code = "pathMap", name = "pathMap", desc = "自动门关联多个逻辑区的线路", type = ProgramConstant.MAP)
    private Map<String, DoorPath> pathMap;

    private Map<String,Object> additional;
    /**
     * 仿真参数编码
     */
    private String simulatorParameterCode = "GLOBAL";
}
