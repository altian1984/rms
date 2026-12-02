package com.dao.matrixMap.entity.logic;

import com.dao.common.Program;
import com.dao.common.ProgramConstant;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 电梯/自动门线路
 *
 * @author Wallen
 * @date 2024/11/27 16:56
 */
@Data
public class DoorPath implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * relationId
     */
    @Program(code = "openRelationIds", name = "openRelationIds", desc = "开门路线", type = ProgramConstant.LIST)
    private List<String> openRelationIds;
    /**
     * 提前申请开点数
     */
    private Integer advanceApplyOpenPoints;
}