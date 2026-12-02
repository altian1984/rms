package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author：wangrifeng
 * @date: 2020/10/28
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class NoStopCell implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "nonStopLocations",name = "nonStopLocations",desc = "不可逗留点位数组",type = ProgramConstant.LIST)
    private List<String> nonStopLocations;

    @Program(code = "nonStopRelations",name = "nonStopRelations",desc = "不可逗留路线数组",type = ProgramConstant.LIST)
    private List<String> nonStopRelations;
}
