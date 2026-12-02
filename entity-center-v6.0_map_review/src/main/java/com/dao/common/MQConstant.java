package com.dao.common;

/**
 * @author：wangrifeng
 * @date: 2020/4/1
 */
public class MQConstant {

    public final static String AMQ_TOPIC = "amq.topic";

    //simulator->wcs
    public static final String WCS_VEHICLE_LOGIN = "RCS_WCS_VEHICLE_LOGIN";

    public static final String WCS_VEHICLE_RT_STATUS = "RCS_WCS_RT_STATUS";

    public static final String WCS_VEHICLE_HARDWARE_STATUS = "RCS_WCS_HARDWARE_STATUS";

    public static final String WCS_VEHICLE_EVENT = "RCS_WCS_VEHICLE_EVENT";

    public static final String WCS_VEHICLE_ERROR = "RCS_WCS_VEHICLE_ERROR";

    public static final String WCS_VEHICLE_HEART_BEAT = "RCS_WCS_VEHICLE_HEART_BEAT";

    public static final String RCS_WCS_RCS_HEART_BEAT = "RCS_WCS_RCS_HEART_BEAT";

    public static final String RCS_WCS_RCS_CONFIG = "RCS_WCS_RCS_CONFIG";

    public static final String RCS_WCS_VEHICLE_NO_CHANGE = "RCS_WCS_VEHICLE_NO_CHANGE";

    public static final String RCS_WCS_RCS_ERROR = "RCS_WCS_RCS_ERROR";

    public static final String COORDINATOR_TRAFFIC_RCS_PATH_ACTION = "COORDINATOR_TRAFFIC_RCS_PATH_ACTION";

    public static final String COORDINATOR_WCS_PATH_ACTION_ACK = "COORDINATOR_WCS_PATH_ACTION_ACK";

    public static final String COORDINATOR_TRAFFIC_MONITOR_PATH_ACTION = "COORDINATOR_TRAFFIC_MONITOR_PATH_ACTION";

    public static final String COORDINATOR_TRAFFIC_MONITOR_PATH_INDEX = "COORDINATOR_TRAFFIC_MONITOR_PATH_INDEX";

    public static final String COORDINATOR_RCS_VEHICLE_CANCEL_TASK = "COORDINATOR_RCS_VEHICLE_CANCEL_TASK";

    public static final String SIMULATOR_CONFIG_CHANGE = "SIMULATOR_CONFIG_CHANGE";

    public static final String COORDINATOR_MAP_CHANGE = "COORDINATOR_MAP_CHANGE";

    public static final String COORDINATOR_MAP_CANCEL = "COORDINATOR_MAP_CANCEL";

    public static final String COORDINATOR_ACTION_SCOPE_CHANGE = "COORDINATOR_ACTION_SCOPE_CHANGE";

    public static final String VEHICLE_SPEED_CONFIG_CHANGE = "VEHICLE_SPEED_CONFIG_CHANGE";

    public static final String COORDINATOR_CHARGER_CHANGE = "COORDINATOR_CHARGER_CHANGE";

    public static final String COORDINATOR_CHARGER_REMOVE = "COORDINATOR_CHARGER_REMOVE";

    /**
     * 充电桩状态-页面刷新状态
     */
    public static final String COORDINATOR_CHARGER_STATUS = "COORDINATOR_CHARGER_STATUS";

    public static final String PLATFORM_PROBLEM_CHANGE = "PLATFORM_PROBLEM_CHANGE";

    /**
     * 发送至wcs处理问题
     */
    public static final String LATENT_LIFTING_WCS_HANDLE_PROBLEM = "LATENT_LIFTING_WCS_HANDLE_PROBLEM";

    /**
     * 发送至Tote处理问题
     */
    public static final String TOTE_WCS_HANDLE_PROBLEM = "TOTE_WCS_HANDLE_PROBLEM";

    /**
     * 发送至WCS的充电桩异常问题
     */
    public static final String WCS_CHARGER_EXCEPTION = "WCS_CHARGER_EXCEPTION";

    /**
     * 发送路由信息发生改变
     */
    public static final String MIX_ROBOT_ROUTE_CHANGING = "MIX_ROBOT_ROUTE_CHANGING";

    /**
     * 任务推送
     */
    public static final String TASK_STATUS_CHANGE = "TASK_STATUS_CHANGE";


}
