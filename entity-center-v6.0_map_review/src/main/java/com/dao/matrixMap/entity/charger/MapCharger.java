package com.dao.matrixMap.entity.charger;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.matrixMap.entity.ChargerCell;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.List;

/**
 * 地图充电桩
 *
 * @author wallen
 * @date 2022/05/17
 */
@Data
@Program(code = "mapCharger",name = "mapCharger",desc = "充电桩信息",type = ProgramConstant.OBJECT)
public class MapCharger implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "chargingCells",name = "chargingCells",desc = "chargerCell数组，充电点",type = ProgramConstant.LIST)
    private List<ChargerCell> chargingCells;

    @Program(code = "angle",name = "angle",desc = "充电桩角度",type = ProgramConstant.INTEGER)
    private Integer angle;

    @Program(code = "name",name = "name",desc = "充电桩名称")
    private String name;
    /**
     * 唯一（不自动生成）
     */
    @Program(code = "code",name = "code",desc = "充电桩code")
    private String code;
}
