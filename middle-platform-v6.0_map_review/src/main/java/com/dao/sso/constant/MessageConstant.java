package com.dao.sso.constant;

/**
 * MessageConstant
 *
 * @author wangrifeng
 */
public interface MessageConstant {

    /**
     * 用户不存在
     */
    String LOGIN_USER_EXIST = "login_user_is_not_exist";

    /**
     * 登录失败，密码错误
     */
    String LOGIN_PASSWORD_ERROR = "login_password_error";

    /**
     * 登录成功
     */
    String LOGIN_SUCCESS = "login_success";

    String LOGOUT_SUCCESS = "logout_success";

    /**
     * 无token，请重新登录
     */
    String NO_TOKEN = "no_token";

    /**
     * 无证书，上传证书
     */
    String NO_CERTIFICATE = "no_certificate";

    String GET_STARTUPCODE = "get_startupcode";

    /**
     * 没有读取到usb
     */
    String NO_READUSB = "no_usbDevice";

    String NO_READUSB_REUPLOAD = "no_usbDevice_reUpload";

    /**
     * 验证失败
     */
    String VALIDATION_FAIL = "validation_fail";

    /**
     * 成功
     */
    String SUCCESS = "success";

    /**
     * 失败
     */
    String FAILED = "failed";

    /**
     * 登录名为空
     */
    String LOGIN_NAME_IS_NULL = "loginName_is_null";

    /**
     * 密码为空
     */
    String PASS_IS_NULL = "pass_is_null";

    /**
     * 用户名存在
     */
    String LOGIN_NAME_IS_EXIST = "login_name_is_exist";

    /**
     * site已存在
     */
    String site_IS_EXIST = "site_is_exist";

    /**
     * site已存在
     */
    String site_IS_EXPIRE = "site_is_expire";

    /**
     * 用户不可用
     */
    String USER_IS_DISABLE = "user_is_disable";

    /**
     * 用户过期
     */
    String USER_IS_EXPIRE = "user_is_expire";

    /**
     * 用户不能设置为不可用
     */
    String USER_CAN_NOT_SET_TO_DISABLE = "user_can_not_set_to_disable";

    /**
     * 参数必填
     */
    String PARAMETER_IS_REQUIRED = "parameter_is_required";

    /**
     * 权限菜单为空
     */
    String MENU_IS_NULL = "menu_is_null";

    /**
     * 权限菜单key错误
     */
    String MENU_KEY_IS_ERROR = "menu_key_is_error";

    /**
     * 权限菜单数据导出失败
     */
    String MENU_DATA_EXPORT_ERROR = "menu_data_export_error";

    /**
     * 角色编码已存在
     */
    String ROLE_CODE_IS_EXIST = "role_code_is_exist";

    /**
     * 角色不存在
     */
    String ROLE_NOT_EXIST = "role_not_exist";

    /**
     * 仓库编码已存在
     */
    String WAREHOUSE_CODE_IS_EXIST = "warehouse_code_is_exist";

    /**
     * 仓库不存在
     */
    String WAREHOUSE_NOT_EXIST = "warehouse_not_exist";

    /**
     * 用户不具有角色
     */
    String USER_NOT_HAS_ROLE = "user_not_has_role";

    /**
     * 用户未分配level
     */
    String USER_NOT_HAS_LEVEL = "user_not_has_level";

    /**
     * 用户未区分个人和app
     */
    String USER_NOT_HAS_TYPE = "user_not_has_type";

    /**
     * 无法创建改level的用户
     */
    String CAN_NOT_CREATE_LEVEL_USER = "can_not_create_level_user";

    /**
     * 当前用户不可创建用户
     */
    String CAN_NOT_CREATE_USER = "can_not_create_user";

    /**
     * 无法创建admin账号
     */
    String CAN_NOT_CREATE_ADMIN_USER = "can_not_create_admin_user";

    /**
     * 用户是应用类型，禁止访问
     */
    String USER_IS_APP_TYPE = "user_is_app_type";
}
