package com.dao.common;

/**
 * 充电桩状态更新类型
 *
 * @author: Wallen
 * @date: 2022/5/12 11:10
 */
public class ChargerStatusChangeConstant {
    /**
     * 开始连接
     */
    public static final String START_CONNECTING = "START_CONNECTING";
    /**
     * 开始充电
     */
    public static final String START_CHARGING = "START_CHARGING";
    /**
     * 结束充电
     */
    public static final String END_CHARGE = "END_CHARGING";
    /**
     * 清除故障
     */
    public static final String CLEAR_ERROR = "CLEAR_ERROR";
    /**
     * 错误码
     */
    public static final String ERROR_CODE = "errorCode";
    /**
     * 离线
     */
    public static final String OFFLINE_CODE = "offline";
}
