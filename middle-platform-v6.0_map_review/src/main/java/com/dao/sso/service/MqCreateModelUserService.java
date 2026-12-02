package com.dao.sso.service;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQModelUserEntity;
import com.dao.sso.entity.MQPermissionEntity;
import com.dao.sso.entity.MQUserEntity;
import com.dao.util.DateUtil;
import com.dao.util.HttpUtil;
import com.dao.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MqCreateModelUserService {

    @Autowired
    private HttpUtil httpUtil;

    @Autowired
    private MqManageConstant mqManageConstant;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserService userService;

    private Logger logger = LoggerFactory.getLogger(MqCreateModelUserService.class);

    /**
     * 替换一个字符串中所有占位符为相对应的siteId
     * @param source 字符串源
     * @param strNew 替换的内容
     */
    private String replaceAllPlaceHolder(String source, String strNew){
        return source.replaceAll(MqManageConstant.site_PLACEHOLDER, strNew);
    }


    /**
     * 根据权限模板批量创建用户
     * @param siteId
     * @param modelId
     * @return
     */
//    /*
    public Map<String, Object> createUsers(String siteId, String modelId) {

        Map<String, Object> map = new HashMap<>();

        try {
            if (!StringUtils.isEmpty(modelId) && !StringUtils.isEmpty(siteId)){

                // 权限验证
                if (!userService.checkUserSiteAuth(Integer.parseInt(siteId))){
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "当前用户对 site" + siteId + " 没有操作权限");
                    return map;
                }

                // 1、根据模板id查出某一个权限模板下所有的用户角色
                Query query = Query.query(Criteria.where("modelId").is(modelId));
                List<MQModelUserEntity> modelUsers = mongoTemplate.find(query, MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);


                if (modelUsers != null && modelUsers.size() != 0){

                    boolean isNewMqUser = false;

                    // 2、循环用户list创建多个用户并设置密码
                    for (int userIndex =0 ;userIndex < modelUsers.size();userIndex++){

                        // 角色中的占位符被 siteId 替换后，就是具体的某个mq用户名了
                        String userName = replaceAllPlaceHolder(modelUsers.get(userIndex).getUserName(), siteId);// mq用户名
                        String userId = modelUsers.get(userIndex).getId();

                        List<MQPermissionEntity> permissionBasics = mongoTemplate.find(Query.query(Criteria.where("userId").is(userId).and("permissionType").is(MqManageConstant.PERMISSION_TYPE_BASIC)),  MQPermissionEntity.class, MqManageConstant.MQ_PERMISSION_COLLECTION);
                        List<MQPermissionEntity> permissionTopics = mongoTemplate.find(Query.query(Criteria.where("userId").is(userId).and("permissionType").is(MqManageConstant.PERMISSION_TYPE_TOPIC)),  MQPermissionEntity.class, MqManageConstant.MQ_PERMISSION_COLLECTION);

//                    logger.info("permissionBasics = " + userIndex + permissionBasics.toString());
//                    logger.info("permissionTopics = " + userIndex + permissionTopics.toString());

                        String mqLoginPassword = PasswordUtil.getRandomPwd(MqManageConstant.PASSWORD_LEN);

                        // 只新增模板中不存在的用户角色
                        if (!mongoTemplate.exists(Query.query(Criteria.where("userName").is(userName)), MqManageConstant.MQ_USER_COLLECTION)){

                            isNewMqUser = true;// 执行到这步说明有新增mq用户的操作
                            // mq用户是否成功创建
                            boolean userIsCreated = httpUtil.createMqUsers(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_CREATE_OR_DELETE_USER, userName, mqLoginPassword);

                            Thread.sleep(50);

                            createMqUsers(siteId, userName, userIsCreated, mqLoginPassword);
                            if (userIsCreated){
                                logger.info("RabbitMQ创建用户：" + userName + "成功");
                            }else {
                                logger.info("RabbitMQ创建用户：" + userName + "失败");
                            }

                            // 用户角色id
                            MQUserEntity mqUser = mongoTemplate.findOne(Query.query(Criteria.where("siteId").is(siteId).and("userName").is(userName)), MQUserEntity.class, MqManageConstant.MQ_USER_COLLECTION);
                            String user_Id = mqUser.getId();
                            String username = mqUser.getUserName();

                            // 3、mq用户创建成功，就给mq用户设置基本权限
                            if (userIsCreated){

                                // 存在多个vhost，基本权限也存在多个
                                if (permissionBasics.size() != 0){
                                    for (int userBasicIndex = 0;userBasicIndex < permissionBasics.size(); userBasicIndex++){
                                        MQPermissionEntity permissionBasic = permissionBasics
                                                .get(userBasicIndex);
                                        // 替换占位符
                                        String vhost = permissionBasic.getVhost();
                                        String configure = httpUtil.replaceAllPlaceHolder(permissionBasic.getConfigure(), siteId);
                                        String write = httpUtil.replaceAllPlaceHolder(permissionBasic.getWrite(), siteId);
                                        String read = httpUtil.replaceAllPlaceHolder(permissionBasic.getRead(), siteId);

                                        MQPermissionEntity permission_basic = new MQPermissionEntity();
                                        permission_basic.setVhost(vhost);
                                        permission_basic.setConfigure(configure);
                                        permission_basic.setWrite(write);
                                        permission_basic.setRead(read);

                                        boolean basicIsCreated = httpUtil.setPermission(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_BASIC_PERMISSION,
                                                permission_basic, userName);

                                        Thread.sleep(50);

                                        // mq_user集合更新文档中对应的字段数据
                                        if (basicIsCreated){
                                            addPermission(vhost, configure, write, read, user_Id, username, MqManageConstant.PERMISSION_TYPE_BASIC);
                                            logger.info("RabbitMQ设置用户：" + userName + "的 Basic 权限成功");
                                        }else {
                                            logger.info("RabbitMQ设置用户：" + userName + "的 Basic 权限失败");
                                        }
                                    }
                                }
                            }

                            // 4、用户创建成功，就给用户设置topic权限
                            if (userIsCreated){
                                // 存在多个 vhost 和 exchange，topic权限也存在多个

                                if(permissionTopics.size() != 0){
                                    for (int userTopicIndex = 0;userTopicIndex < permissionTopics.size(); userTopicIndex++){
                                        MQPermissionEntity permissionTopic = permissionTopics
                                                .get(userTopicIndex);
                                        // 替换占位符
                                        String vhost = permissionTopic.getVhost();
                                        String exchange = permissionTopic.getExchange();
                                        String write = httpUtil.replaceAllPlaceHolder(permissionTopic.getWrite(), siteId);
                                        String read = httpUtil.replaceAllPlaceHolder(permissionTopic.getRead(), siteId);

                                        MQPermissionEntity permission_topic = new MQPermissionEntity();
                                        permission_topic.setVhost(vhost);
                                        permission_topic.setExchange(exchange);
                                        permission_topic.setWrite(write);
                                        permission_topic.setRead(read);

                                        boolean topicIsCreated = httpUtil.setPermission(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_TOPIC_PERMISSION, permission_topic, userName);

                                        Thread.sleep(50);

                                        // mq_user集合更新文档中对应的字段数据
                                        if (topicIsCreated){
                                            addPermission(vhost, exchange, write, read, user_Id, username, MqManageConstant.PERMISSION_TYPE_TOPIC);
                                            logger.info("RabbitMQ设置用户：" + userName + "的 Topic 权限成功");
                                        }else {
                                            logger.info("RabbitMQ设置用户：" + userName + "的 Topic 权限失败");
                                        }
                                    }
                                }

                            }

                        }


                    }

                    if (isNewMqUser){
                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                        map.put(MqManageConstant.KEY_MESSAGE, "使用模板创建新用户操作成功");
                    }else {
                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                        map.put(MqManageConstant.KEY_MESSAGE, "要创建的mq用户均已存在");
                    }

                }else {
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "所查权限模板下用户角色为空");
                }

            }else {
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "请求参数值为空");
            }
        }catch (Exception e){
            e.printStackTrace();
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "使用模板创建用户发生异常：" + e.getMessage());
        }

        return map;
    }


    // mq_permission集合中添加一个权限文档
    private void addPermission(String vhost, String configureOrExchange, String write, String read, String userId, String userName, String permissionType) {

        String createDate = DateUtil.format(new Date());
        String updateDate = "";
        String creator = UserThreadLocalManager.getUser().getUsername();
        String modifier = "";

        MQPermissionEntity permissionBasic = new MQPermissionEntity();
        permissionBasic.setUserId(userId);
        permissionBasic.setUserName(userName);
        permissionBasic.setVhost(vhost);
        if (permissionType.equals(MqManageConstant.PERMISSION_TYPE_BASIC)){
            permissionBasic.setConfigure(configureOrExchange);
        }else {
            permissionBasic.setExchange(configureOrExchange);
        }
        permissionBasic.setWrite(write);
        permissionBasic.setRead(read);
        permissionBasic.setCreateDate(createDate);
        permissionBasic.setUpdateDate(updateDate);
        permissionBasic.setCreator(creator);
        permissionBasic.setModifier(modifier);
        permissionBasic.setPermissionType(permissionType);

        mongoTemplate.insert(permissionBasic, MqManageConstant.MQ_PERMISSION_COLLECTION);
    }
//    */

    /**
     * 设置mq用户基本权限失败后，数据库更新表示权限设置不成功的默认值
     * @param user
     * @param update
     */
    private void updateBasicFailed(String user, Update update) {
//        update.set("basicVhost", MqManageConstant.MQ_USER_NULL_VALUE);
//        update.set("basicConfigure", MqManageConstant.MQ_USER_NULL_VALUE);
//        update.set("basicWrite", MqManageConstant.MQ_USER_NULL_VALUE);
//        update.set("basicRead", MqManageConstant.MQ_USER_NULL_VALUE);
//        mongoTemplate.updateFirst(Query.query(Criteria.where("username").is(user)), update, MqManageConstant.MQ_USER_COLLECTION);
    }

    /**
     * 保存创建成功的用户信息到数据库中
     * @param siteId
     * @param userName
     * @param userIsCreated
     * @param password
     */
    private void createMqUsers(String siteId, String userName, boolean userIsCreated, String password) {
        if (userIsCreated){
//            if (mongoTemplate.collectionExists(MqManageConstant.MQ_USER_COLLECTION)){
//                if (!mongoTemplate.exists(Query.query(Criteria.where("userName").is(userName)),MqManageConstant.MQ_USER_COLLECTION)){
//                    // 不存在用户，新增操作
//                    insertUser(siteId, userName, password);
//                }
//            }else {
//                // mq用户集合不存在，直接新增操作
//                insertUser(siteId, userName, password);
//            }
            insertUser(siteId, userName, password);
        }
    }

    /**
     * 集合插入文档：包含了用户的基础信息，不包含权限信息部分
     * @param siteId
     * @param user
     */
    private void insertUser(String siteId, String user, String password) {
        MQUserEntity userEntity = new MQUserEntity();
        userEntity.setCreateDate(DateUtil.format(new Date()));
        userEntity.setSiteId(siteId);
        userEntity.setUpdateDate("");
        userEntity.setUserName(user);
        userEntity.setPassword(password);
        // 新增创建者和修改者
        userEntity.setCreator(UserThreadLocalManager.getUser().getUsername());
        userEntity.setModifier("");
        userEntity.setTags(MqManageConstant.MQ_USER_TAGS_DEFAULT);
        mongoTemplate.insert(userEntity, MqManageConstant.MQ_USER_COLLECTION);
    }
}
