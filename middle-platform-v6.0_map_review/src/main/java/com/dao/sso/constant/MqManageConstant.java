package com.dao.sso.constant;

import org.springframework.stereotype.Component;

@Component
//@Data
//@ConfigurationProperties(prefix = "sso.rabbitmq")
public class MqManageConstant {

    //@Value("${sso.rabbitmq.basic_auth.admin_username}")
    public String MQ_USERNAME;

    //@Value("${sso.rabbitmq.basic_auth.admin_password}")
    public String MQ_PASSWORD;

    //@Value("${sso.rabbitmq.mq_root_path}")
    public String MQ_HOST_PORT;

    public String URL_CREATE_OR_DELETE_USER = "/api/users/name";// 创建mq用户、删除某个mq用户或更新用户密码
    public String URL_BASIC_PERMISSION = "/api/permissions/vhost/user";// 设置mq用户的基本权限
    public String URL_TOPIC_PERMISSION = "/api/topic-permissions/vhost/user";// 设置mq用户的topic权限
    public String URL_VHOSTS = "/api/vhosts";// 获取mq中所有的vhost
    public String URL_VHOST_EXCHANGES = "/api/exchanges/vhost";// 获取mq中所有的exchange
    public String URL_USERS = "/api/users";// 查询所有mq用户列表
    public String URL_USER_BASICS = "/api/users/mqUser/permissions";// 获取某用户的所有basic权限，mqUser表示某一用户
    public String URL_USER_TOPICS = "/api/users/mqUser/topic-permissions";// 获取某用户的所有topic权限，mqUser表示某一用户


    // mac 快捷键提示 大小写互相转换 ：⌘ + ⇧ + u。

//    public static final String MQ_USERNAME = "guest";
//    public static final String MQ_PASSWORD = "guest";

    public static final String PERMISSION_TYPE_BASIC = "basic";
    public static final String PERMISSION_TYPE_TOPIC = "topic";

    public static final String EXCHANGE_AMQ_DEFAULT = "amq.default";

    public static final String site_PLACEHOLDER = "<site>";// 用 siteId 替换该 占位符

    public static final String COMMON_PATH = "/sso/mqManage";

    public static final String MQ_MODEL_COLLECTION = "mq_model";// mongodb 数据库集合：权限模板集合
    public static final String MQ_MODEL_USER_COLLECTION = "mq_model_user";// mongodb 数据库集合：权限模板下的用户角色集合
    public static final String MQ_PERMISSION_COLLECTION = "mq_permission";// mongodb 数据库集合：模板用户的权限集合或是已创建mq用户的权限集合
    public static final String MQ_OPTIONAL_MODEL_USERS_COLLECTION = "mq_optional_model_users";// mongodb 数据库集合：所有可选模板用户角色集合
    public static final String MQ_USER_COLLECTION = "mq_user";// mongodb 数据库集合：各个site下所有的mq用户集合

    // rcs、maptool、charger和proxy 4个mq登录用户
    public static final String MQ_LOGIN_USERNAME_RCS = "RCS-S" + site_PLACEHOLDER;
    public static final String MQ_LOGIN_USERNAME_MAPTOOL = "MapTool-S" + site_PLACEHOLDER;
    public static final String MQ_LOGIN_USERNAME_CHARGER = "Charger-S" + site_PLACEHOLDER;
    public static final String MQ_LOGIN_USERNAME_PROXY = "PROXY-S" + site_PLACEHOLDER;
    public static final int PASSWORD_LEN = 8;// mq登录用户密码长度
    public static final String MQ_LOGIN_PASSWORD_DEFAULT = "mushiny@njCo";// 创建site下所有mq登录用户时的默认密码
    public static final String MQ_USER_TAGS_DEFAULT = "";

//    public static final String MQ_USER_NULL_VALUE = "Error";// mq_user集合中某个文档中的key不存在时该key对应value的值

    // 接口新增、修改和删除操作返回的key
    public static final String KEY_CODE = "code";
    public static final String KEY_MESSAGE = "message";

    public static final int CODE_SUCCESS = 1;// 操作成功码
    public static final int CODE_FAILED = -1;// 操作失败码

    // rcs 用户默认权限
    // 由于默认虚拟主机名为“/”，因此需要将其编码为“%2F”
    public static final String MODEL_BASIC_PERMISSION_RCS_VHOST = "/";
    public static final String MODEL_BASIC_PERMISSION_RCS_CONFIGURE = "^mqtt-subscription-.*$";
    public static final String MODEL_BASIC_PERMISSION_RCS_WRITE = "^(mqtt-subscription-.*|amq\\.topic)$";
    public static final String MODEL_BASIC_PERMISSION_RCS_READ = "^(mqtt-subscription-.*|amq\\.topic)$";
    public static final String MODEL_TOPIC_PERMISSION_RCS_VHOST = "/";
    public static final String MODEL_TOPIC_PERMISSION_RCS_EXCHANGE = "amq.topic";
    public static final String MODEL_TOPIC_PERMISSION_RCS_WRITE = "^WCS_.*$";
    public static final String MODEL_TOPIC_PERMISSION_RCS_READ = "^S" + site_PLACEHOLDER +"_.*$";

    // mapTool 用户默认权限
    public static final String MODEL_BASIC_PERMISSION_MAPTOOL_VHOST = "/";
    public static final String MODEL_BASIC_PERMISSION_MAPTOOL_CONFIGURE = "^stomp-subscription-.*$";
    public static final String MODEL_BASIC_PERMISSION_MAPTOOL_WRITE = "^(stomp-subscription-.*|amq\\.topic)$";
    public static final String MODEL_BASIC_PERMISSION_MAPTOOL_READ = "^(stomp-subscription-.*|amq\\.topic)$";
    public static final String MODEL_TOPIC_PERMISSION_MAPTOOL_VHOST = "/";
    public static final String MODEL_TOPIC_PERMISSION_MAPTOOL_EXCHANGE = "amq.topic";
    public static final String MODEL_TOPIC_PERMISSION_MAPTOOL_WRITE = "";
    public static final String MODEL_TOPIC_PERMISSION_MAPTOOL_READ = "^.*s"+ site_PLACEHOLDER +"$";

    // charger 用户默认权限
    public static final String MODEL_BASIC_PERMISSION_CHARGER_VHOST = "/";
    public static final String MODEL_BASIC_PERMISSION_CHARGER_CONFIGURE = "^(site" + site_PLACEHOLDER + "|RCS_CHARGING_PILE_.*_site" + site_PLACEHOLDER + "|WCS_RCS_MAP_RESPONSE_site" + site_PLACEHOLDER + ")$";
    public static final String MODEL_BASIC_PERMISSION_CHARGER_WRITE = "^(site" + site_PLACEHOLDER + "|amq\\.topic|amq\\.default|MAP_CHARGER_BOARD|RCS_CHARGING_PILE_.*_site" + site_PLACEHOLDER + "|WCS_RCS_MAP_RESPONSE_site" + site_PLACEHOLDER + ")$";
    public static final String MODEL_BASIC_PERMISSION_CHARGER_READ = "^(site" + site_PLACEHOLDER + "|RCS_CHARGING_PILE_.*_site" + site_PLACEHOLDER + "|WCS_RCS_MAP_RESPONSE_site" + site_PLACEHOLDER + ")$";
    public static final String MODEL_TOPIC_PERMISSION_CHARGER_VHOST = "/";
    public static final String MODEL_TOPIC_PERMISSION_CHARGER_EXCHANGE = "amq.topic";
    public static final String MODEL_TOPIC_PERMISSION_CHARGER_WRITE = "^(RCS_WCS_MAP_REQUEST|MAP_CHARGER_BOARD.*|CHARGER_HEART_BEAT)$";
    public static final String MODEL_TOPIC_PERMISSION_CHARGER_READ = "^$";

    // proxy 用户默认权限
    public static final String MODEL_BASIC_PERMISSION_PROXY_VHOST = "/";
    public static final String MODEL_BASIC_PERMISSION_PROXY_CONFIGURE = "^(site" + site_PLACEHOLDER + "|amq\\.topic|HARDWARE_PRINT|PROXY.*|WMS_PROXY_.*_" + site_PLACEHOLDER + ")$";
    public static final String MODEL_BASIC_PERMISSION_PROXY_WRITE = "^(site" + site_PLACEHOLDER + "|amq\\.topic|HARDWARE_PRINT|PROXY.*|WMS_PROXY_.*_" + site_PLACEHOLDER + ")$";
    public static final String MODEL_BASIC_PERMISSION_PROXY_READ = "^(site" + site_PLACEHOLDER + "|amq\\.topic|HARDWARE_PRINT|PROXY.*|WMS_PROXY_.*_" + site_PLACEHOLDER + ")$";
    public static final String MODEL_TOPIC_PERMISSION_PROXY_VHOST = "/";
    public static final String MODEL_TOPIC_PERMISSION_PROXY_EXCHANGE = "amq.topic";
    public static final String MODEL_TOPIC_PERMISSION_PROXY_WRITE = "PROXY_LIGHT_RESPONSE_QUEUE";
    public static final String MODEL_TOPIC_PERMISSION_PROXY_READ = "PROXY_LIGHT_RESPONSE_QUEUE";

}
