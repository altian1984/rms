package com.dao.common.topic;

/**
 * @author altian
 * @description:
 * @date 2020/07/07
 */
public class DaoPubCommonTopic {

    /**
     * 急停状态变化推送
     */
    public static final String EMERGENCY_STOP_CHANGE = "EMERGENCY_STOP_CHANGE.";

    public static final String LOCK_RESPONSE = "_LOCK_RESPONSE";//锁格成功回复
    public static final String BATCH_LOCK_RESPONSE = "_BATCH_LOCK_RESPONSE";//批量锁格成功回复
    public static final String WCS_TO_RCS_PATH_ACTION = "_WCS_TO_RCS_PATH_ACTION";//发送任务给小车
    public static final String VEHICLE_LOGIN_RESPONSE = "_VEHICLE_LOGIN_RESPONSE";//确认小车登录
    public static final String RCS_HEARTBEAT_RESPONSE = "_RCS_HEARTBEAT_RESPONSE";//RCS心跳回复
    public static final String VEHICLE_CHECK_LOCKED_CELL = "_VEHICLE_CHECK_LOCKED_CELL";//检查是否还需要锁格
    public static final String RCS_CONFIG_RESPONSE = "_RCS_CONFIG_RESPONSE";//返回RCS配置内容
    public static final String VEHICLE_CANCEL_TASK = "_VEHICLE_CANCEL_TASK";//取消vehicle正在执行的任务
    public static final String COMMON_ACK = "_COMMON_ACK";//公用消息确认（必须带msgId）
    public static final String PLATFORM_RCS_COMMON_ACK = "PLATFORM_RCS_COMMON_ACK";//公用消息确认（必须带msgId）
    public static final String REQ_RCS_RELOAD_CONFIG = "_REQ_RCS_RELOAD_CONFIG";//要求rcs重新加载配置
    public static final String VEHICLE_TASK_EXECUTOR = "VEHICLE_TASK_EXECUTOR";//Vehicle执行任务
    public static final String VEHICLE_TASK_GENERATOR = "VEHICLE_TASK_GENERATOR";//Vehicle执行任务
    public static final String VEHICLE_DOWNLOAD_LOG = "VEHICLE_DOWNLOAD_LOG";//下载Vehicle小车日志
    public static final String VEHICLE_UPLOAD_FILE = "VEHICLE_UPLOAD_FILE";//上传文件给小车
    public static final String VEHICLE_RESTORATION_COMMAND = "VEHICLE_RESTORATION_COMMAND";//发送复位命令
    public static final String VEHICLE_COMMAND = "_VEHICLE_COMMAND";//小车动作命令
    /**
     * 任务状态变化推送
     */
    public static final String TASK_STATUS_CHANGE = "TASK_STATUS_CHANGE";

    /**
     * 事件消息推送
     */
    public static final String CUSTOM_EVENT_MESSAGE = "CUSTOM_EVENT_MESSAGE";

    /**
     * 恢复任务运行
     */
    public static final String VEHICLE_RESUME = "VEHICLE_RESUME";

    /**
     * exchangeName
     */
    public static final String AMQ_TOPIC = "amq.topic";

    /**
     * Vehicle到达该点的mq消息
     */
    public static final String ARRIVE_SPECIFIED_CELL_MESSAGE = "ARRIVE_SPECIFIED_CELL_MESSAGE";

    public static final String CARRY_STORE_GROUP_TASK = "CARRY_STORE_GROUP_TASK";

    /**
     * 推送RfId的消息
     */
    public static final String LATENT_LIFTING_ROBOT_RFID_REPORTING = "LATENT_LIFTING_ROBOT_RFID_REPORTING";

    /**
     * 货架位置发生改变
     */
    public static final String LOAD_CELL_CHANGE = "LOAD_CELL_CHANGE";

    /**
     * 要求小车重新读取rfId
     */
    public static final String PLATFORM_WCS_RCS_VEHICLE_FUNCTION_COMMAND = "PLATFORM_WCS_RCS_VEHICLE_FUNCTION_COMMAND";

    /**
     * 储位变化
     */
    public static final String STORE_CHANGE = "STORE_CHANGE";

    /**
     * 车辆实时消息
     */
    public static final String VEHICLE_REALTIME_INFO = "VEHICLE_REALTIME_INFO";

    /**
     * 车辆颜色变化
     */
    public static final String VEHICLE_COLOUR_CHANGE = "VEHICLE_COLOUR_CHANGE";

    /**
     * 充电桩状态变化
     */
    public static final String CHARGER_STATE_CHANGE = "CHARGE_STATE_CHANGE";

    /**
     * 车辆故障上报
     */
    public static final String VEHICLE_ERROR_REPORT = "VEHICLE_ERROR_REPORT";

    public static final String PARTITION_ESTOP = "PARTITION_ESTOP";


    /**
     * 推送自动呼叫配置至页面
     */
    public static final String MONITOR_AUTO_TASK_CONFIG = "monitor_auto_task_config.";

}
