package com.dao.sso.service;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQPermissionEntity;
import com.dao.sso.entity.MQUserEntity;
import com.dao.util.DateUtil;
import com.dao.util.HttpUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;

/**
 * 查询所有已经创建的mq用户信息，某个用户信息的增加、修改和删除
 */
@Service
public class MqUserService {

    @Autowired
    private HttpUtil httpUtil;

    @Autowired
    private MqManageConstant mqManageConstant;

    @Autowired
    private MongoTemplate mongoTemplate;

    private Logger logger = LoggerFactory.getLogger(MqUserService.class);

    /**
     * 查询所有用户信息
     * @param id mq用户id
     * @return
     */
    public List<MQUserEntity> queryMqUsers(String id) {
        List<MQUserEntity> mqUsers = new ArrayList<>();

        if (id != null){// 传了id这个参数
//            logger.info("带模板id参数");
            Query query = Query.query(Criteria.where("_id").is(id));
            if (!id.isEmpty() && mongoTemplate.exists(query, MqManageConstant.MQ_USER_COLLECTION)){
                mqUsers = mongoTemplate.find(query, MQUserEntity.class, MqManageConstant.MQ_USER_COLLECTION);
            }
        }else {// 没传id这个参数 - 查询所有模板
//            logger.info("不带模板id参数");
            if (mongoTemplate.collectionExists(MqManageConstant.MQ_USER_COLLECTION)){
                mqUsers = mongoTemplate.findAll(MQUserEntity.class, MqManageConstant.MQ_USER_COLLECTION);
            }
        }

        return mqUsers;
    }


    // 删除某个已创建的mq用户
    public Map<String, Object> deleteMqUser(String userId) {
        Map<String, Object> map = new HashMap<>();
        if (!StringUtils.isEmpty(userId)){
            try {
                Query query = Query.query(Criteria.where("_id").is(userId));
                MQUserEntity mqUserEntity = mongoTemplate.findOne(query, MQUserEntity.class, MqManageConstant.MQ_USER_COLLECTION);
                // 调用mq管理接口删除该用户
                if (mqUserEntity != null){
                    boolean mqUserIsDeleted = httpUtil.deleteMqUser(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_CREATE_OR_DELETE_USER, mqUserEntity.getUserName());
                    if (!mqUserIsDeleted){
                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                        map.put(MqManageConstant.KEY_MESSAGE, "调用管理接口删除用户失败");
                    }else {
                        // 1、删除mq_permission集合中该用户的所有权限
                        mongoTemplate.remove(Query.query(Criteria.where("userId").is(userId)), MqManageConstant.MQ_PERMISSION_COLLECTION);
                        // 2、删除mq_user集合中的mq用户
                        mongoTemplate.remove(query, MqManageConstant.MQ_USER_COLLECTION);

                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                        map.put(MqManageConstant.KEY_MESSAGE, "删除mq用户成功");// 删除成功
                    }
                }else {
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "mq用户不存在或已删除");
                }

            }catch (Exception e){
                e.printStackTrace();
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "删除mq用户出现异常");// 其他
                return map;
            }
        }else {
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");// 请求参数的值为空
        }

        return map;
    }

    /**
     * 更新mq用户的密码
     * @param mqUserId
     * @param password
     * @param loginUpdated false表示只更新数据库中密码，mq用户登录密码不作更新、true表示数据库和mq用户的登录密码均作更新
     * @return
     */
    public Map<String, Object> updateMqUserPassword(String mqUserId, String password, boolean loginUpdated) {

        Map<String, Object> map = new HashMap<>();

        try {
            if (!StringUtils.isEmpty(mqUserId) && !StringUtils.isEmpty(password)){
                Query query = Query.query(Criteria.where("_id").is(mqUserId));
                Update update = new Update();
                update.set("password", password);
                update.set("updateDate", DateUtil.format(new Date()));
                update.set("modifier", UserThreadLocalManager.getUser().getUsername());
                // 更新数据库密码
                mongoTemplate.updateFirst(query, update, MqManageConstant.MQ_USER_COLLECTION);

                MQUserEntity mqUserEntity = mongoTemplate.findOne(query, MQUserEntity.class,
                        MqManageConstant.MQ_USER_COLLECTION);
                if(loginUpdated){

                    // 更新mq登录密码操作
                    boolean passwordIsUpdated = httpUtil.updateMqUserPassword(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_CREATE_OR_DELETE_USER,
                            mqUserEntity.getUserName(), mqUserEntity.getPassword(), mqUserEntity.getTags());

                    if (passwordIsUpdated){
                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                        map.put(MqManageConstant.KEY_MESSAGE, "更新mq用户登录密码成功");
                        return map;
                    }else {
                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                        map.put(MqManageConstant.KEY_MESSAGE, "更新mq用户登录密码失败");
                        return map;
                    }
                }

                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                map.put(MqManageConstant.KEY_MESSAGE, "更新mq用户数据库密码成功");
            }else {
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");// 请求参数的值为空
            }
        }catch (Exception e){
            e.printStackTrace();
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "更新mq用户密码发生异常");
            return map;
        }

        return map;
    }

    /**
     * 设置mq用户权限
     * @param mqPermission
     * @return
     */
    public Map<String, Object> setMqUserPermission(MQPermissionEntity mqPermission) {

        Map<String, Object> map = new HashMap<>();

        try {

//            logger.info("RabbitMQ:" + mqPermission.toString());

            MQPermissionEntity permission = new MQPermissionEntity();
            Update update = new Update();

            // basic 权限设置
            if (mqPermission.getUserId() != null && mqPermission.getPermissionType() != null
                    && mqPermission.getPermissionType().equals(MqManageConstant.PERMISSION_TYPE_BASIC)
                    && mqPermission.getConfigure() != null){

                // 调用 mq管理接口 设置权限
                boolean isSuccess = httpUtil.setPermission(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_BASIC_PERMISSION, mqPermission, mqPermission.getUserName());
                if (isSuccess){
                    // 如果与集合中任一 vhost 不相同，那么新增一个 basic 权限
                    Query queryBasic = Query.query(Criteria.where("vhost").is(mqPermission.getVhost()).and("userId").is(mqPermission.getUserId()).and("permissionType").is(MqManageConstant.PERMISSION_TYPE_BASIC));
                    if (!mongoTemplate.exists(queryBasic, MqManageConstant.MQ_PERMISSION_COLLECTION)){
                        permission.setUserId(mqPermission.getUserId());

                        permission.setConfigure(mqPermission.getConfigure());
                        addPermission(mqPermission, permission);
                    }else {
                        // 否则，更新操作
                        update.set("configure", mqPermission.getConfigure());
                        updatePermission(mqPermission, update, queryBasic);
                    }

                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                    map.put(MqManageConstant.KEY_MESSAGE, "设置权限成功");
                    return map;
                }else{
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "设置权限失败");
                    return map;
                }

            }

            // topic 权限设置
            if (mqPermission.getUserId() != null && mqPermission.getPermissionType() != null
                    && mqPermission.getPermissionType().equals(MqManageConstant.PERMISSION_TYPE_TOPIC)
                    && mqPermission.getExchange() != null){

                boolean isSuccess = httpUtil.setPermission(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_TOPIC_PERMISSION, mqPermission, mqPermission.getUserName());
                if (isSuccess){
                    // 如果与集合中任一 vhost与exchange组合 不相同，那么新增一个 topic 权限
                    Query queryTopic = Query.query(Criteria.where("vhost").is(mqPermission.getVhost()).and("exchange").is(mqPermission.getExchange()).and("userId").is(mqPermission.getUserId()).and("permissionType").is(MqManageConstant.PERMISSION_TYPE_TOPIC));
                    if (!mongoTemplate.exists(queryTopic, MqManageConstant.MQ_PERMISSION_COLLECTION)){
                        permission.setUserId(mqPermission.getUserId());

                        permission.setExchange(mqPermission.getExchange());
                        addPermission(mqPermission, permission);
                    }else {
                        // 否则，更新操作
                        update.set("exchange", mqPermission.getExchange());
                        updatePermission(mqPermission, update, queryTopic);
                    }

                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                    map.put(MqManageConstant.KEY_MESSAGE, "设置权限成功");
                    return map;
                }else{
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "设置权限失败");
                    return map;
                }

            }

            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "请求体字段缺失");

        }catch (Exception e){
            e.printStackTrace();
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "设置mq用户权限发生异常");
            return map;
        }

        return map;
    }

    // 提取方法
    private void updatePermission(MQPermissionEntity mqPermission, Update update, Query queryBasic) {
        update.set("vhost", mqPermission.getVhost());
        update.set("write", mqPermission.getWrite());
        update.set("read", mqPermission.getRead());
        update.set("updateDate", DateUtil.format(new Date()));
        update.set("modifier", UserThreadLocalManager.getUser().getUsername());
        mongoTemplate.updateFirst(queryBasic, update, MqManageConstant.MQ_PERMISSION_COLLECTION);
    }

    // 提取方法
    private void addPermission(MQPermissionEntity mqPermission, MQPermissionEntity permission) {
        permission.setVhost(mqPermission.getVhost());
        permission.setWrite(mqPermission.getWrite());
        permission.setRead(mqPermission.getRead());
        permission.setUserName(mqPermission.getUserName());
        permission.setCreateDate(DateUtil.format(new Date()));
        permission.setUpdateDate("");
        permission.setCreator(UserThreadLocalManager.getUser().getUsername());
        permission.setModifier("");

        permission.setPermissionType(mqPermission.getPermissionType());

        mongoTemplate.insert(permission, MqManageConstant.MQ_PERMISSION_COLLECTION);
    }

    /**
     *
     * @param permissionId
     * @return
     */
    public Map<String, Object> clearMqUserPermission(String permissionId) {
        Map<String ,Object> map = new HashMap<>();

        try {

            if (!StringUtils.isEmpty(permissionId)){
                Query query = Query.query(Criteria.where("_id").is(permissionId));
                if (mongoTemplate.exists(query, MqManageConstant.MQ_PERMISSION_COLLECTION)){

                    // 1、调用 mq管理接口 执行清除操作
                    MQPermissionEntity permission = mongoTemplate.findOne(Query.query(Criteria.where("_id").is(permissionId)),
                            MQPermissionEntity.class, MqManageConstant.MQ_PERMISSION_COLLECTION);

                    String permissionType = permission.getPermissionType();

                    // 清除的是 basic 权限
                    boolean isDeleted = false;
                    if (permissionType.equals(MqManageConstant.PERMISSION_TYPE_BASIC)){
                        isDeleted = httpUtil.clearPermission(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_BASIC_PERMISSION, permission);
                    }

                    // 清除的是 topic 权限
                    if (permissionType.equals(MqManageConstant.PERMISSION_TYPE_TOPIC)){
                        isDeleted = httpUtil.clearPermission(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_TOPIC_PERMISSION, permission);
                    }

                    if (isDeleted){
                        // 2、操作1清除成功后，再将数据库中对应的用户权限清除
                        mongoTemplate.remove(query, MqManageConstant.MQ_PERMISSION_COLLECTION);
                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                        map.put(MqManageConstant.KEY_MESSAGE, "权限清除成功");
                        return map;
                    }

                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "清除权限失败");

                }else {
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "权限不存在或已经清除");
                }
            }else {
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");
            }

        }catch (Exception e){
            e.printStackTrace();
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "清除权限异常");
            return map;
        }

        return map;
    }
}
