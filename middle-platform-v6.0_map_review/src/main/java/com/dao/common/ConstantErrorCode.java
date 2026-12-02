package com.dao.common;

/**
 * 错误故障码常量类
 *
 * @author Wesley
 */
public class ConstantErrorCode {

    /**
     * 货架码不匹配
     */
    public static final int POD_UNMATCH_ERROR_CODE = 0x200B;

    /**
     * 货架码扫不到
     */
    public static final int POD_UNFIND_ERROR_CODE = 0x2008;
    public static final int CHARGE_ERROR = 0x9001;
    public static final int CHARGE_ERROR_2 = 0xffff9001;
    public static final int CHARGE_CONNECT_TIMEOUT = 0x9002;
    public static final int CHARGE_CONNECT_TIMEOUT_2 = 0xffff9002;
    public static final int CHARGE_TIME_OUT = 0x9003;
    public static final int CHARGE_TIME_OUT_2 = 0xffff9003;

    public static int getConvertErrorCode(int errorCode) {
        switch (errorCode) {
            case POD_UNMATCH_ERROR_CODE:
                return 1;
            case POD_UNFIND_ERROR_CODE:
                return 2;
            default:
                return 0;
        }
    }


}
