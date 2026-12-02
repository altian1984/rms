package com.dao.alert.entity;

public class AlertErrorCode {
    public static final String LOW_BATTERY = "LOW_BATTERY";
    public static final String VEHICLE_OFFLINE = "VEHICLE_OFFLINE";
    public static final String VEHICLE_OFFLINE_IN_TASK = "VEHICLE_OFFLINE_IN_TASK";
    public static final String VEHICLE_ERROR = "VEHICLE_ERROR";
    public static final String TASK_ERROR = "TASK_ERROR";
    public static final String TASK_FAILED_IN_PIPELINE = "TASK_FAILED_IN_PIPELINE";
    public static final String TASK_SEND_FAILED = "TASK_SEND_FAILED";

    //路径计算失败
    public static final String TASK_PATH_CALCULATION_FAILED = "TASK_PATH_CALCULATION_FAILED";
    //动作长时间未执行
    //路径动作执行超时
    public static final String TASK_PATH_ACTION_EXECUTING_OVERTIME = "TASK_PATH_ACTION_EXECUTING_OVERTIME";

    public static final String DEVICE_ACTION_EXECUTING_OVERTIME = "DEVICE_ACTION_EXECUTING_OVERTIME";

    public static String  getCode(String titleKey){
        String code ="";
        switch (titleKey){
            case "platform.errorNotification.title.vehicle.lowBattery":
                code = AlertErrorCode.LOW_BATTERY;
                break;
            case "platform.errorNotification.title.vehicle.vehicleOffline":
                code = AlertErrorCode.VEHICLE_OFFLINE;
                break;
            case "platform.errorNotification.title.vehicle.vehicleOfflineInTask":
                code = AlertErrorCode.VEHICLE_OFFLINE_IN_TASK;
                break;
            case "platform.errorNotification.title.vehicle.vehicleError":
                code = AlertErrorCode.VEHICLE_ERROR;
                break;
            case "platform.errorNotification.title.task.taskError":
                code = AlertErrorCode.TASK_ERROR;
                break;
            case "platform.errorNotification.title.task.taskFailInPipeLine":
                code = AlertErrorCode.TASK_FAILED_IN_PIPELINE;
                break;
            case "platform.errorNotification.title.task.taskSendFail":
                code = AlertErrorCode.TASK_SEND_FAILED;
                break;
            case "platform.errorNotification.title.task.pathCalculationFailed":
                code = AlertErrorCode.TASK_PATH_CALCULATION_FAILED;
                break;
            case "platform.errorNotification.title.task.pathActionExecutingOvertime":
                code = AlertErrorCode.TASK_PATH_ACTION_EXECUTING_OVERTIME;
                break;
        }
        return code;
    }
}
