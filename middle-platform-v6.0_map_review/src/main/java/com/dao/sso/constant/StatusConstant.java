package com.dao.sso.constant;

/**
 * StatusConstant
 *
 * @author wangrifeng
 */
public interface StatusConstant {

    /**
     * 返回码200
     */
    String STATUS_200 = "200";

    /**
     * 返回码错误码403
     */
    String STATUS_403 = "403";

    /**
     * 返回码错误码500
     */
    String STATUS_500 = "500";

    /**
     * 成功
     */
    String SUCCESS = "0";

    /**
     * 失败
     */
    String FAILED = "-1";

    /**
     * 登录名为空
     */
    String LOGIN_NAME_IS_NULL = "1000";

    /**
     * 证书不存在
     */
    String NO_CERTIFICATE = "1001";

    /**
     * 未获取授权码
     */
    String GET_STARTUPCODE = "1002";

    /**
     * 证书未到生效期
     */
    String CERTIFICATE_NO_EFFECT = "1003";

    /**
     * 证书未有权限
     */
    String CERTIFICATE_NO_URL = "1004";

    /**
     * 证书未到生效期
     */
    String CERTIFICATE_REGION_ERROR = "1005";


}
