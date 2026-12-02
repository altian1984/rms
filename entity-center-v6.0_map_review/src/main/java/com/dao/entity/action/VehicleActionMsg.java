package com.dao.entity.action;

import lombok.Data;

/**
 * 动作详细信息，主要用来将动作转报文
 * @author Jie.Tan
 * @date 2022/3/21 4:02 PM
 */
@Data
public class VehicleActionMsg {

    byte msgCode; // 报文对应的动作码

    byte finishCode; // 完成消息对应的动作码

    boolean isMuNormalAction ;// 牧星的普通动作,是这种方式的话，参数列表第一个参数会放到 报文动作参数位置；参数列表第一个参数会放到 参数类型位置

    byte[] customMsg; // 自定义动作报文

    public VehicleActionMsg(byte msgCode, byte finishCode) {
        this.msgCode = msgCode;
        this.finishCode = finishCode;
    }


    public VehicleActionMsg(byte msgCode) {
        this.msgCode = msgCode;
        this.isMuNormalAction = true;
    }
}
