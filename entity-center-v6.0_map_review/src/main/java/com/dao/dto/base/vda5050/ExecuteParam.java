package com.dao.dto.base.vda5050;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 地图编程执行条件
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExecuteParam implements Serializable {

    private static final long serialVersionUID = 1L;

    //小车载具状态
    private Boolean hasLoad;

    //载具规格
    private List<String> loadGroups;

    //自定义任务code
    private List<String> customTaskCodes;

    /**
     * 自定义任务变量 key-自定义任务code，value-对应变量
     */
    private Map<String, Map<String,List<String>>> customTaskParams;

    //是否是最后一个点
    private Boolean isEndLocation;

    //是否是指定点位
    private String locationId;

    //js
    private String parser;
}
