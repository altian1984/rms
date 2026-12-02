package com.dao.station;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StationProxyTask {

    //循环条件-当满足条件时跳出
    private List<String> whileExpression;

    //执行条件
    private List<String> executeExpression;

    //跳过条件
    private List<String> skipExpression;

    private Map<String,Object> params;

    //任务取消后是否补发
    private Boolean reExecuteAfterCancel = true;

    //是否直接下发下一个task
    private Boolean isSendNext = false;

    private Boolean useWaitVehicle = false;

    //自定义任务
    private String customTaskCode;

    //StationTypeDTO中params的key
    private String taskParamsKey;
}
