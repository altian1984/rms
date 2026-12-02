package com.dao.entity.device.connect;

import lombok.Data;

import java.util.Map;

@Data
public class PLCOperationInfo {
    private PLCAddressOperateType operateType;//正常来说 读的动作可以监听触发其他任务，，写的动作可以根据读其他来判断完成。
    private PLCAddressType addressType;
    private String plcId;
    private int address;//地址
    private int quantity = 1;//数量
    private int slaveId = 1;//设备id
    private Integer value; //写入的值
    private Integer writeLocation;//目标位数
    private Integer currentValue;//当前值
    private Integer targetValue;//目标值
    private Integer location;//目标位数
    private Boolean isMonitor = false;//是否监听 触发其他动作
    private Boolean needCheck = true;//下发后是否需要确认检查 默认true
    private Integer checkTimes = 30;//默认检查次数
    private Integer interval = 100;//默认检查间隔 100ms

    //opcua参数
    private String commandHex;
    private String identifier;

    //http参数
    private String url;
    private Map<String,Object> headers;
    private float timeOut;
    private String json;
    private String params;
    private String methodType;

    private String tcpHex;

    //s7
    private Integer dbNumber;

}
