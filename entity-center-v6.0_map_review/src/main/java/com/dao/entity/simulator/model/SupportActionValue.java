package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 支持的动作
 *
 * @author wallen
 * @date 2023/4/26 13:52
 */
@Data
public class SupportActionValue {
    /**
     * 动作名称
     */
    private ParameterStringModel actionName;
    /**
     * 动作类型
     */
    private ParameterStringModel actionType;
    /**
     * 阻塞类型
     */
    private ParameterStringModel blockingType;
    /**
     * 动作范围
     */
    private ActionScope actionScope;
    /**
     * 动作参数
     */
    private ActionParameter actionParameter;

    /**
     * 动作类型
     *
     * @return
     */
    public String getActionTypeValue(){
        if (this.getActionType() == null || this.getActionType().getValue() ==null) {
            return null;
        }
        return this.getActionType().getValue().getValue();
    }
    /**
     * 阻塞类型
     *
     * @return
     */
    public String getBlockingTypeValue(){
        if (this.getBlockingType() == null || this.getBlockingType().getValue() ==null) {
            return null;
        }
        return this.getBlockingType().getValue().getValue();
    }
}
