package com.dao.common.topic;

/**
 * @author wangrifeng
 * @description: 发送到rcs的mq信息,统一加前缀“${CLUSTERID}”
 * @date 2020/04/28
 */
public class DaoPubRcsTopic {

    /**
     * exchangeName
     */
    public static final String AMQ_TOPIC = "amq.topic";

    /**
     * 发送小车动作命令
     */
    public static final String PLATFORM_TRAFFIC_RCS_VEHICLE_COMMAND =  "PLATFORM_TRAFFIC_RCS_VEHICLE_COMMAND";


    /**
     * 锁格成功回复
     */
    public static final String LOCK_RESPONSE = "LOCK_RESPONSE";

    /**
     * 批量锁格成功回复
     */
    public static final String BATCH_LOCK_RESPONSE = "BATCH_LOCK_RESPONSE";

    /**
     * 检查是否还需要锁格
     */
    public static final String VEHICLE_CHECK_LOCKED_CELL = "VEHICLE_CHECK_LOCKED_CELL";


    /**
     *小车登陆回复
     */
    public static final String PLATFORM_WCS_RCS_VEHICLE_LOGIN_RESPONSE =  "PLATFORM_WCS_RCS_VEHICLE_LOGIN_RESPONSE";

    /**
     *RCS配置订阅
     */
    public static final String PLATFORM_WCS_RCS_CONFIG_RESPONSE =  "PLATFORM_WCS_RCS_CONFIG_RESPONSE";

    /**
     *公用ACK
     */
    public static final String PLATFORM_WCS_RCS_COMMON_ACK =  "PLATFORM_WCS_RCS_COMMON_ACK";

    /**
     *要求RCS重新加载配置
     */
    public static final String PLATFORM_WCS_RCS_RELOAD_CONFIG =  "PLATFORM_WCS_RCS_RELOAD_CONFIG";

    /**
     *RCS心跳回复
     */
    public static final String PLATFORM_WCS_RCS_RCS_HEARTBEAT_RESPONSE =  "PLATFORM_WCS_RCS_RCS_HEARTBEAT_RESPONSE";

    /**
     * 潜伏式升级/日志类
     */
    public static final String PLATFORM_RCS_WCS_VEHICLE_FILE =  "PLATFORM_RCS_WCS_VEHICLE_FILE";

    /**
     * 下载Vehicle小车日志
     */
    public static final String PLATFORM_WCS_RCS_VEHICLE_DOWNLOAD_LOG_COMMAND =  "PLATFORM_WCS_RCS_VEHICLE_DOWNLOAD_LOG_COMMAND";

    /**
     * 上传文件给小车
     */
    public static final String PLATFORM_WCS_RCS_VEHICLE_UPLOAD_FILE_COMMAND =  "PLATFORM_WCS_RCS_VEHICLE_UPLOAD_FILE_COMMAND";

    /**
     * 发送复位命令
     */
    public static final String PLATFORM_WCS_RCS_VEHICLE_RESTORATION_COMMAND =  "PLATFORM_WCS_RCS_VEHICLE_RESTORATION_COMMAND";

}
