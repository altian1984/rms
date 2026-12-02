package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 充电点位
 *
 * @author wangrifeng
 * @description:
 * @date 2020/04/17
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChargerCell implements Serializable {

    /**
     * 矫正cellId
     */
    @Program(code = "locationId",name = "locationId",desc = "充电桩调整小车位姿点位")
    private String locationId;

    /**
     * 充电停留cellId
     */
    @Program(code = "chargerLocationId",name = "chargerLocationId",desc = "充电停留点位id")
    private String chargerLocationId;

    //物理角度
    @Program(code = "angle",name = "angle",desc = "小车充电角度",type = ProgramConstant.INTEGER)
    private Integer angle;

    //实际角度
    @Program(code = "nangle",name = "nangle",desc = "小车充电导航角度",type = ProgramConstant.INTEGER)
    private Integer nangle;

    //距离
    @Program(code = "distance",name = "distance",desc = "supportType数组，支持车类型",type = ProgramConstant.INTEGER)
    private Integer distance;

    /**
     * 机器人类型
     */
    @Program(code = "supportTypes",name = "supportTypes",desc = "supportType数组，支持车类型",type = ProgramConstant.LIST)
    private List<SupportType> supportTypes;
}
