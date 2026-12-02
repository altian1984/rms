package com.dao.tasklog;

public class TaskLogConstant {

    public final static String CANCEL_LOG_ID = "CANCEL_TASK";//取消任务
    public final static String CANCEL_LOG_NAME = "platform.taskLog.cancelTask";
    public final static String FORCE_STANDBY_LOG_ID = "FORCE_STANDBY";//退出错误
    public final static String FORCE_STANDBY_LOG_NAME = "platform.taskLog.forceStandBy";
    public final static String EXIT_HIGH_TEMPERATURE_LOG_ID = "EXIT_HIGH_TEMPERATURE";//退出高温
    public final static String EXIT_HIGH_TEMPERATURE_LOG_NAME = "platform.taskLog.exitHighTemperature";
    public final static String MAINTAIN_LOG_ID = "MAINTAIN";//进入维护
    public final static String MAINTAIN_LOG_NAME = "platform.taskLog.maintain";
    public final static String LOAD_CHANGE_LOG_ID = "LOAD_CHANGE";//修改载具
    public final static String LOAD_CHANGE_LOG_NAME = "platform.taskLog.load.change";
    public final static String LOAD_CHANGE_LOG_DESCRIPTION = "platform.taskLog.load.change.description";
    public final static String STORAGE_CHANGE_LOG_ID = "STORAGE_CHANGE";//修改储位
    public final static String STORAGE_CHANGE_LOG_NAME = "platform.taskLog.storage.change";
    public final static String LOCK_TASK_LOAD_DELETE_LOG_ID = "LOCK_TASK_LOAD_DELETE";//删除任务载具锁
    public final static String LOCK_TASK_LOAD_DELETE_LOG_NAME = "platform.taskLog.lock.task.load";
    public final static String LOCK_TASK_VEHICLE_DELETE_LOG_ID = "LOCK_TASK_VEHICLE_DELETE";//删除任务车辆锁
    public final static String LOCK_TASK_VEHICLE_DELETE_LOG_NAME = "platform.taskLog.lock.task.vehicle";
    public final static String LOCK_TASK_TARGET_DELETE_LOG_ID = "LOCK_TASK_TARGET_DELETE";//删除任务目标锁
    public final static String LOCK_TASK_TARGET_DELETE_LOG_NAME = "platform.taskLog.lock.task.target";
    public final static String LOCK_TASK_STORAGE_DELETE_LOG_ID = "LOCK_TASK_STORAGE_DELETE";//删除任务储位锁锁
    public final static String LOCK_TASK_STORAGE_DELETE_LOG_NAME = "platform.taskLog.lock.task.storage";
    public final static String UPDATE_MAP_EXIST_TASK_EXECUTING_LOG_ID = "UPDATE_MAP_EXIST_TASK_EXECUTING";//修改激活中的地图有任务正在执行
    public final static String UPDATE_MAP_EXIST_TASK_EXECUTING_LOG_NAME = "platform.taskLog.update.map.exist.task";
    public final static String GROUP_CHANGE_LOG_ID = "GROUP_CHANGE";//修改分组
    public final static String GROUP_CHANGE_LOG_NAME = "platform.taskLog.group.change";
    public final static String CHARGER_ERROR = "CHARGER_ERROR";
    public final static String CHARGER_ERROR_NAME = "platform.taskLog.charger.error";
    public final static String SWITCH_TASK = "SWITCH_TASK";
    public final static String SWITCH_TASK_NAME = "platform.taskLog.switch.vehicle";

    public final static String CREATE_TASK = "CREATE_TASK";
    public final static String CREATE_TASK_NAME = "platform.taskLog.create.task";

    public final static String CREATE_TASK_FAILED = "CREATE_TASK_FAILED";
    public final static String CREATE_TASK_FAILED_NAME = "platform.taskLog.create.task.failed";

    public final static String CREATE_TASK_REQUIRED = "CREATE_TASK_REQUIRED";
    public final static String CREATE_TASK_REQUIRED_NAME = "platform.taskLog.create.task.required";
    public final static String PUSH_NOTIFY = "PUSH_NOTIFY";
    public final static String PUSH_NOTIFY_NAME = "platform.taskLog.push.notify.name";

    public final static String GENERATE_TASK = "GENERATE_TASK";
    public final static String GENERATE_TASK_NAME = "platform.taskLog.task.generate.task";

    public final static String RELEASE_TASK = "RELEASE_TASK";
    public final static String RELEASE_TASK_NAME = "platform.taskLog.task.recover.task";

    public final static String PAUSE_TASK = "PAUSE_TASK";
    public final static String PAUSE_TASK_NAME = "platform.taskLog.task.pause.task";

    public final static String PATH_CALCAULATE_FAILED = "PATH_CALCAULATE_FAILED"; // 路径计算失败
    public final static String PATH_CALCAULATE_FAILED_NAME = "platform.taskLog.task.path.calculate.failed.name"; // 路径计算失败
}
