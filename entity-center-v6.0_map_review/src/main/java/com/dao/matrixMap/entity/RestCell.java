package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.common.SortType;
import com.dao.entity.resource.MemberDTO;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/04/17
 */
@Data
public class RestCell implements Serializable {

    private String code;

    private String name;

    /**
     * locationId
     */
    @Program(code = "locationIds",name = "locationIds",desc = "停车点位",type = ProgramConstant.LIST)
    private List<CellAngle> restLocations;

    @Transient
    private Map<String,CellAngle> restLocationMap;

    /**
     * 机器人类型
     */
    @Program(code = "supportTypes",name = "supportTypes",desc = "supportType数组，支持车类型",type = ProgramConstant.LIST)
    private List<SupportType> supportTypes;

    /**
     * 排序方式
     */
    private SortType sortType;
}
