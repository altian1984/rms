package com.dao.util;

public class Constant {
    public static final String ACK_STATUS_OK = "Ok";
    public static final String ACK_STATUS_FAILED = "Failed";
    public static final String VEHICLE_EVENT_STOP = "STOP";
    public static final String VEHICLE_EVENT_BUFFER = "BUFFER";
    public static final String VEHICLE_EVENT_SCAN = "SCAN";
    public static final String VEHICLE_EVENT_CANCEL = "CANCEL";
    public static final String VEHICLE_EVENT_END = "END";
    public static final String LIMIT = "LIMIT";
    public static final String BALANCE = "BALANCE";
    /**
     * vehicle暂停事件
     */
    public static final String VEHICLE_EVENT_PAUSE = "PAUSE";

    public static final String STORE = "STORE";

    public static final String MODEL = "MODEL";

    public static final String TARGET = "TARGET";

    public static final String LOCK = "LOCK";

    public static final String UNLOCK = "UNLOCK";

    public static final String CONFIRM = "CONFIRM";

    public static final String RELEASE = "RELEASE";

    public static final String DEFAULT = "DEFAULT";

    public static final String GLO = "GLO";

    /**
     * vehicle消息上报事件
     */
    public static final String VEHICLE_EVENT_COMMON = "COMMON";

    /**
     * 电梯消息上报事件
     */
    public static final String ELEVATOR_EVENT = "ELEVATOR";

    /**
     * 消息确认
     */
    public static final String VEHICLE_EVENT_ACK = "ACK";

    public static final Integer DIRECTION_A = 0;
    public static final Integer DIRECTION_B = 1;
    public static final Integer DIRECTION_C = 2;
    public static final Integer DIRECTION_D = 3;

    public static final Integer ANGLE_A = 0;
    public static final Integer ANGLE_B = 90;
    public static final Integer ANGLE_C = 180;
    public static final Integer ANGLE_D = 270;

    public static final Integer POD_DIRECTION_A = 0;
    public static final Integer POD_DIRECTION_B = 1;
    public static final Integer POD_DIRECTION_C = 2;
    public static final Integer POD_DIRECTION_D = 3;

    //POD各方向角度
    public static final Integer POD_ANGLE_A = 0;
    public static final Integer POD_ANGLE_B = 90;
    public static final Integer POD_ANGLE_C = 180;
    public static final Integer POD_ANGLE_D = 270;

    //工作站各方向
    public static final Integer WORKSTATION_DIRECTION_UP = 0;
    public static final Integer WORKSTATION_DIRECTION_RIGHT = 1;
    public static final Integer WORKSTATION_DIRECTION_DOWN = 2;
    public static final Integer WORKSTATION_DIRECTION_LEFT = 3;

    //工作站各方向角度
    public static final Integer WORKSTATION_ANGLE_UP = 90;
    public static final Integer WORKSTATION_ANGLE_RIGHT = 0;
    public static final Integer WORKSTATION_ANGLE_DOWN = 270;
    public static final Integer WORKSTATION_ANGLE_LEFT = 180;

    public static final String HYPHEN = "-";
    public static final String EMPTY = "";
    public static final String UNDERLINE = "_";

    //任务步数
    public static final Integer TASK_STEP_ZERO = 0;
    public static final Integer TASK_STEP_ONE = 1;
    public static final Integer TASK_STEP_TWO = 2;
    public static final Integer TASK_STEP_THREE = 3;
    public static final Integer TASK_STEP_FOUR = 4;
    public static final Integer TASK_STEP_FIVE = 5;
    public static final Integer TASK_STEP_SIX = 6;
    public static final Integer TASK_STEP_SEVEN = 7;
    public static final Integer TASK_STEP_EIGHT = 8;
    public static final Integer TASK_STEP_NINE = 9;
    public static final Integer TASK_STEP_TEN = 10;

    //任务结束条件
    public static final String ARRIVE = "arrive";
    public static final String CONNECT_CHARGER = "connect_charger";
    public static final String ARRIVE_WITH_POD_UP = "arrive_with_pod_up";
    public static final String ARRIVE_WITH_POD_DOWN = "arrive_with_pod_down";
    public static final String ARRIVE_WITH_ENOUGH_BATTERY = "arrive_with_enough_battery";

    //锁格时候用的锁前缀
    public static final String LOCKER_CELL_PREFIX = "LOCKER_CELL_PREFIX_";

    //绑定小车时候用的锁前缀
    public static final String LOCKER_VEHICLE_PREFIX_ = "LOCKER_VEHICLE_PREFIX_";

    //绑定任务时候用的锁前缀
    public static final String LOCKER_TASK_PREFIX_ = "LOCKER_TASK_PREFIX_";


    //workstation pod queue 锁前缀
    public static final String LOCKER_WST_POD_Q_PREFIX = "LOCKER_WST_POD_Q_PREFIX_";

    //充电任务的步数
    public static final int CHARGE_TASK_TOTAL_STEP = 2;
    public static final int CHARGE_TASK_EMPTY_RUN_STEP_INDEX = 0;
    public static final int CHARGE_TASK_BUTT_CHARGER_STEP_INDEX = 1;

    //休息区任务步数
    public static final int REST_TASK_TOTAL_STEP = 1;
    public static final int REST_TASK_EMPTY_RUN_STEP_INDEX = 0;

    public static final int MAX_RETRY_TIMES = 5;

    public static final String NORMAL = "NORMAL";

    /**
     * 配置文件名
     */
    public static final String SYSTEM_PARAM_CONFIG_PATH = "/systemParamDefaultConfig.json";
    public static final String TRANSLATION_INIT_FILE = "/wcs-service.json";
    public static final String TEMPLATE_FILE_NAME = "template.json";

    public static final String EVENT_SYSTEM_ACTION_PREFIX = "event_system_action_";
    public static final String SYSTEM_ACTION_PREFIX = "SYSTEM_ACTION_";
    public static final String ADAPTER_HANDLER = "ADAPTER_HANDLER_";
    public static final String ADAPTER_LOCK = "ADAPTER_LOCK_";
    public static final String SIMPLE_CHARGER_ADAPTER = "SIMPLE_CHARGER_ADAPTER";
    public static final String SIMPLE_CHARGER_TYPE_CODE = "STANDARD-DEFAULT";
    public static final String ADAPTER_FILE_HANDLER = "ADAPTER_FILE_HANDLER_";
    public static final String DEVICE_TYPE_PREFIX = "DEVICE_TYPE_";
    public static final String SIMULATOR_HANDLER = "SIMULATOR_HANDLER_";
    public static final String VEHICLE_STATUS = "VEHICLE_STATUS_";
    public static final String VEHICLE_ACTION = "VEHICLE_ACTION_";
    public static final String VEHICLE_TASK = "VEHICLE_TASK_";
    public static final String VEHICLE_TASK_POOL = "VEHICLE_TASK_POOL_";
    public static final String VEHICLE_LOCK_POOL = "VEHICLE_LOCK_POOL_";
    public static final String CUSTOM_TASK = "CUSTOM_TASK_";
    public static final String VEHICLE_CHARGE = "VEHICLE_CHARGE_";
    public static final String VEHICLE_CHARGE_HANDLER = "VEHICLE_CHARGE_HANDLER_";
    public static final String VEHICLE_COMMAND = "VEHICLE_COMMAND_";
    public static final String LOAD_TYPE_PREFIX = "LOAD_TYPE_";
    public static final String LOAD_TYPE_SERVICE = "LOAD_TYPE_SERVICE_";
    public static final String STORAGE_TYPE_SERVICE = "STORAGE_TYPE_SERVICE_";
    public static final String STORAGE_MODE = "STORAGE_MODE_";
    public static final String VEHICLE_TYPE = "VEHICLE_TYPE_";
    public static final String TASK_ORDER = "TASK_ORDER_";
    public static final String STATION_PROXY = "STATION_PROXY_";
    public static final String STATION_PLUGIN = "STATION_PLUGIN_";
    public static final String stepLoad = "sys_loads";
    public static final String stepStorage = "sys_storages";
    public static final String stepTargetLocation = "sys_target_location_id";
    public static final String stepTargetLogic = "sys_target_logic";
    public static final String stepTargetAngle = "sys_target_Angle";
    public static final String stepTargetResource = "sys_target_resource_id";
    public static final String stepTargetResourceType = "sys_target_resource_type_code";
    public static final String vehicleContainers = "sys_vehicle_storage_loads";
    public static final String vehicleLogic = "sys_vehicle_logic";
    public static final String nextStepObj = "next_step_obj";


    public static final String ADAPTER_ABUTMENT = "ADAPTER_ABUTMENT_";
    public static final String ADAPTER_PATH_ACTION_TASK_ABUTMENT = "ADAPTER_PATH_ACTION_TASK_ABUTMENT_";
    public static final String ADAPTER_INFO = "ADAPTER_INFO_";
    public static final String VEHICLE_STEP_TASK = "VEHICLE_STEP_TASK_";
    public static final String PARSER = "PARSER";

    public static final String length = "length";
    public static final String width = "width";
    public static final String height = "height";
    public static final String radius = "radius";
    public static final String front = "front";
    public static final String rear = "rear";
    public static final String left = "left";
    public static final String right = "right";

    //插件
    public static final String PLUGIN_MODEL = "PLUGIN_MODEL_";

    //编程JS  Nashorn
    public static final String PROGRAM_NASHORN = "PROGRAM_NASHORN_";

    public static final String dao = "dao";
    public static final String noParking = "noParking";

    public static final String PRIORITY = "PRIORITY";

    public static final String CREATE_TIME = "CREATE_TIME";

    public static final String SCORE = "SCORE";

    public static final String TASK_EXECUTE_POOL = "TASK_EXECUTE_POOL";

    public static final String CONFIG = "CONFIG";

    public static final String system_scene = "system-rmp";
}
