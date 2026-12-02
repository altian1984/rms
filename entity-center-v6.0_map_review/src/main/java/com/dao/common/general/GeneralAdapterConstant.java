package com.dao.common.general;

/**
 * @author wallen
 * @date 2022/11/24 17:31
 */
public class GeneralAdapterConstant {
    public final static String ADAPTER_TYPE_ID = "GENERAL_ADAPTER";

    /**
     * 小车任务错误定义
     */
    public static final String VEHICLE_ERROR_TITLE_PREFIX = "platform.errorNotification.title.vehicle.";
    public static final String VEHICLE_ERROR_DETAIL_PREFIX = "platform.errorNotification.detail.vehicle.";

    public static final String VEHICLE_WARN_TIMEOUT_TITLE = VEHICLE_ERROR_TITLE_PREFIX + "warnTimeout";

    public static final String VEHICLE_WARN_TIMEOUT_CONTENT = VEHICLE_ERROR_DETAIL_PREFIX + "warnTimeout";

    public static final String VEHICLE_ERROR_TIMEOUT_TITLE = VEHICLE_ERROR_TITLE_PREFIX + "errorTimeout";

    public static final String VEHICLE_ERROR_TIMEOUT_CONTENT = VEHICLE_ERROR_DETAIL_PREFIX + "errorTimeout";

}
