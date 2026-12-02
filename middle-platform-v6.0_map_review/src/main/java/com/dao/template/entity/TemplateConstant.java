package com.dao.template.entity;

/**
 * @author：wangrifeng
 * @date: 2020/5/8
 */
public class TemplateConstant {

    public static final String TEMPLATE_CHANGE = "COORDINATOR_TEMPLATE_CHANGE";

    public static final String TEMPLATE_UI_SEND = "COORDINATOR_TEMPLATE_UI_SEND";

    /**
     * 问题提醒邮件的语言
     */
    public final static String PROBLEM_REMIND_EMAIL_LANGUAGE = "problem_remind_email_language";

    /**
     * 健康报告邮件地址
     */
    public static final String HEALTH_REPORT_EMAIL_ADDRESS = "health_report_email_address";

    /**
     * 涉及地址码总数
     */
    public static final String INVOLVE_ADDRESS_NUM = "involve_address_num";

    /**
     * Vehicle丢码总次数
     */
    public static final String VEHICLE_MISSCODE_COUNT = "vehicle_misscode_count";

    /**
     * 涉及Vehicle总数量
     */
    public static final String INVOLVE_VEHICLE_NUM = "involve_vehicle_num";

    /**
     * 地址码丢码总数量
     */
    public static final String ADDRESS_MISSCODE_COUNT = "address_misscode_count";

    /**
     * 发送健康报告最小任务总数
     */
    public static final String HEALTH_REPORT_MIN_TASK_NUM = "health_report_min_task_num";

    /**
     * 客户端需要的时区
     */
    public static final String CLIENT_TIMEZONE_ID = "client_timezone_id";

    /**
     * 发送健康报告邮件的时间
     */
    public static final String SEND_HEALTH_EMAIL_TIME = "send_health_email_time";

    /**
     * 最小充电电流
     */
    public static final String BATTERY_VALUE_MIN = "battery_value_min";

    /**
     * 充电电流系数
     */
    public static final String CHARGE_BATTER_COEFFICIENT = "charge_battery_coefficient";

    /**
     * 是否开启按照温度进行充电
     */
    public static final String IS_BATTERY_BY_TEMPERATURE = "is_battery_by_temperature";

    /**
     * 使用Latent_wcs
     */
    public static final String USE_LATENT_LIFTING_WCS = "use_latent_lifting_wcs";

    /**
     * 使用tote-wcs
     */
    public static final String USE_TOE_WCS = "use_tote_wcs";

    /**
     * 数据的归档周期
     */
    public static final String DATA_BACKUP_PERIOD = "data_backup_period_day";

    /**
     * 数据的归档周期
     */
    public static final String taskLogAndAlertPeriodDay = "taskLogAndAlertPeriodDay";

    /**
     * 归档数据的保存时间
     */
    public static final String DATA_HISTORY_HOLD_MONTH = "data_history_hold_month";
}
