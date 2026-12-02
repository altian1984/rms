package com.dao.common.topic;

/**
 * 用于地图维护工具 监听状态
 */
public class DaoPubMonitorTopic {

    public static final String MONITOR_LOAD = "ui_monitor_load.";//load状态 举例，发送给site1  ui_monitor_pod.s1
    public static final String LOAD_TRIGGER_TIME = "ui_load_trigger_time.";
    public static final String MONITOR_Vehicle = "monitor_vehicle.";//vehicle状态
    public static final String MONITOR_TASK = "monitor_vehicle_task.";//确定下发给vehicle的任务
    public static final String MONITOR_CHARGER = "monitor_charger.";//充电桩状态
    public static final String MONITOR_WORKSTATION = "monitor_workstation.";//工作站状态
    public static final String MONITOR_POD_TO_WORKSTATION = "monitor_pod_to_workstation.";//pod到站信息
    public static final String MONITOR_OVERALL_VEHICLE_STATUS = "monitor_overall_vehicle_status.";//所有vehicle状态
    public static final String MONITOR_OVERALL_VEHICLE_POWER = "monitor_overall_vehicle_power.";//所有vehicle电量情况

    //public static final String MONITOR_Vehicle = "tote_monitor_vehicle.";//vehicle状态
    //public static final String MONITOR_OVERALL_VEHICLE_STATUS = "tote_monitor_overall_vehicle_status.";//所有vehicle状态
    //public static final String MONITOR_OVERALL_VEHICLE_POWER = "tote_monitor_overall_vehicle_power.";//所有vehicle电量情况
    public static final String MONITOR_TOTE_TO_WORKSTATION = "tote_monitor_tote_to_workstation.";//料箱机器人到站信息

    /**
     * 推送上报料车上料仓位置状态 vehicleCode toteCodes
     */
    public static final String MONITOR_VEHICLE_TOTE_STATUS = "tote_monitor_vehicle_tote_status.";

    /**
     * 推送料箱位置变化 binCode toteCode toteActionType
     */
    public static final String MONITOR_WORK_BIN_CHANGE = "tote_monitor_work_bin_change.";

    /**
     * 推送自动呼叫，释放工作站任务配置
     */
    public static final String MONITOR_AUTO_CALL_WORKSTATION_TASK = "monitor_auto_call_workstation_task.";

    /**
     * 推送暂停任务的事件至页面
     */
    public static final String MONITOR_PAUSE_TASK_EVENT = "monitor_pause_task_event.";

    /**
     * 推送自动呼叫配置至页面
     */
    public static final String MONITOR_AUTO_TASK_CONFIG = "monitor_auto_task_config.";

    /**
     * 告警推送页面显示 显示告警图标
     */
    public static final String MONITOR_ALERT_CENTER = "ui_monitor_alert.";

    /**
     * error告警数量 推送
     */
    public static final String MONITOR_ERROR_ALERT_CENTER = "ui_monitor_error_alert.";
    /**
     * 模拟设备状态 举例，发送给site1  ui_monitor_simulator_device.s1
     */
    public static final String MONITOR_SIMULATOR_DEVICE = "ui_monitor_simulator_device.";
}
