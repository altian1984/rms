package com.dao.sso.service;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQModelEntity;
import com.dao.sso.entity.MQModelOptionalUsersEntity;
import com.dao.sso.entity.MQModelUserEntity;
import com.dao.sso.entity.MQPermissionEntity;
import com.dao.util.DateUtil;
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

@Service
public class MqModelUserService {

    @Autowired
    private MongoTemplate mongoTemplate;

    private Logger logger = LoggerFactory.getLogger(MqModelUserService.class);

    /**
     * 新增模板用户角色时，记得需要设置对应的用户角色权限
     * @param modelId
     * @param userName
     * @return
     */
    public Map<String, Object> insert(String modelId, String userName) {

        Map<String ,Object> map = new HashMap<>();

        try {

            if (!StringUtils.isEmpty(modelId) && !StringUtils.isEmpty(userName)){

                if (mongoTemplate.exists(Query.query(Criteria.where("userName").is(userName).and("modelId").is(modelId)), MqManageConstant.MQ_MODEL_USER_COLLECTION)){
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "该权限模板用户角色已经存在");
                    return map;
                }

                MQModelEntity model = mongoTemplate.findOne(Query.query(Criteria.where("_id").is(modelId)), MQModelEntity.class, MqManageConstant.MQ_MODEL_COLLECTION);

                MQModelUserEntity modelUserEntity = new MQModelUserEntity();

                modelUserEntity.setModelId(modelId);
                modelUserEntity.setModelName(model.getModelName());
                modelUserEntity.setUserName(userName);
                modelUserEntity.setCreateDate(DateUtil.format(new Date()));
                modelUserEntity.setUpdateDate("");
                modelUserEntity.setCreator(UserThreadLocalManager.getUser().getUsername());
                modelUserEntity.setModifier("");

                // 1、mq_model_user集合新增一个文档
                mongoTemplate.insert(modelUserEntity, MqManageConstant.MQ_MODEL_USER_COLLECTION);

                // 2、mq_permission集合也新增一个文档
                MQModelUserEntity dbModelUser = mongoTemplate.findOne(Query.query(Criteria.where("userName").is(userName)),
                        MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);

                MQPermissionEntity mqPermissionBasic = new MQPermissionEntity();
                MQPermissionEntity mqPermissionTopic = new MQPermissionEntity();

                setProperty(dbModelUser, mqPermissionBasic, MqManageConstant.PERMISSION_TYPE_BASIC);

                setProperty(dbModelUser, mqPermissionTopic, MqManageConstant.PERMISSION_TYPE_TOPIC);
                // 以 rcs 开头的用户
                if (userName.toLowerCase().startsWith("rcs")){

                    mqPermissionBasic.setVhost(MqManageConstant.MODEL_BASIC_PERMISSION_RCS_VHOST);
                    mqPermissionBasic.setConfigure(MqManageConstant.MODEL_BASIC_PERMISSION_RCS_CONFIGURE);
                    mqPermissionBasic.setWrite(MqManageConstant.MODEL_BASIC_PERMISSION_RCS_WRITE);
                    mqPermissionBasic.setRead(MqManageConstant.MODEL_BASIC_PERMISSION_RCS_READ);

                    mqPermissionTopic.setVhost(MqManageConstant.MODEL_TOPIC_PERMISSION_RCS_VHOST);
                    mqPermissionTopic.setExchange(MqManageConstant.MODEL_TOPIC_PERMISSION_RCS_EXCHANGE);
                    mqPermissionTopic.setWrite(MqManageConstant.MODEL_TOPIC_PERMISSION_RCS_WRITE);
                    mqPermissionTopic.setRead(MqManageConstant.MODEL_TOPIC_PERMISSION_RCS_READ);
                }

                if (userName.toLowerCase().startsWith("maptool")){
                    mqPermissionBasic.setVhost(MqManageConstant.MODEL_BASIC_PERMISSION_MAPTOOL_VHOST);
                    mqPermissionBasic.setConfigure(MqManageConstant.MODEL_BASIC_PERMISSION_MAPTOOL_CONFIGURE);
                    mqPermissionBasic.setWrite(MqManageConstant.MODEL_BASIC_PERMISSION_MAPTOOL_WRITE);
                    mqPermissionBasic.setRead(MqManageConstant.MODEL_BASIC_PERMISSION_MAPTOOL_READ);

                    mqPermissionTopic.setVhost(MqManageConstant.MODEL_TOPIC_PERMISSION_MAPTOOL_VHOST);
                    mqPermissionTopic.setExchange(MqManageConstant.MODEL_TOPIC_PERMISSION_MAPTOOL_EXCHANGE);
                    mqPermissionTopic.setWrite(MqManageConstant.MODEL_TOPIC_PERMISSION_MAPTOOL_WRITE);
                    mqPermissionTopic.setRead(MqManageConstant.MODEL_TOPIC_PERMISSION_MAPTOOL_READ);
                }

                if (userName.toLowerCase().startsWith("charger")){
                    mqPermissionBasic.setVhost(MqManageConstant.MODEL_BASIC_PERMISSION_CHARGER_VHOST);
                    mqPermissionBasic.setConfigure(MqManageConstant.MODEL_BASIC_PERMISSION_CHARGER_CONFIGURE);
                    mqPermissionBasic.setWrite(MqManageConstant.MODEL_BASIC_PERMISSION_CHARGER_WRITE);
                    mqPermissionBasic.setRead(MqManageConstant.MODEL_BASIC_PERMISSION_CHARGER_READ);

                    mqPermissionTopic.setVhost(MqManageConstant.MODEL_TOPIC_PERMISSION_CHARGER_VHOST);
                    mqPermissionTopic.setExchange(MqManageConstant.MODEL_TOPIC_PERMISSION_CHARGER_EXCHANGE);
                    mqPermissionTopic.setWrite(MqManageConstant.MODEL_TOPIC_PERMISSION_CHARGER_WRITE);
                    mqPermissionTopic.setRead(MqManageConstant.MODEL_TOPIC_PERMISSION_CHARGER_READ);
                }

                if (userName.toLowerCase().startsWith("proxy")){
                    mqPermissionBasic.setVhost(MqManageConstant.MODEL_BASIC_PERMISSION_PROXY_VHOST);
                    mqPermissionBasic.setConfigure(MqManageConstant.MODEL_BASIC_PERMISSION_PROXY_CONFIGURE);
                    mqPermissionBasic.setWrite(MqManageConstant.MODEL_BASIC_PERMISSION_PROXY_WRITE);
                    mqPermissionBasic.setRead(MqManageConstant.MODEL_BASIC_PERMISSION_PROXY_READ);

                    mqPermissionTopic.setVhost(MqManageConstant.MODEL_TOPIC_PERMISSION_PROXY_VHOST);
                    mqPermissionTopic.setExchange(MqManageConstant.MODEL_TOPIC_PERMISSION_PROXY_EXCHANGE);
                    mqPermissionTopic.setWrite(MqManageConstant.MODEL_TOPIC_PERMISSION_PROXY_WRITE);
                    mqPermissionTopic.setRead(MqManageConstant.MODEL_TOPIC_PERMISSION_PROXY_READ);
                }

                mongoTemplate.insert(mqPermissionBasic, MqManageConstant.MQ_PERMISSION_COLLECTION);
                mongoTemplate.insert(mqPermissionTopic, MqManageConstant.MQ_PERMISSION_COLLECTION);

                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                map.put(MqManageConstant.KEY_MESSAGE, "新增权限模板用户角色成功");

            }else {
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");
            }

        }catch (Exception e){
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "新增权限模板用户角色异常");
            e.printStackTrace();
            return map;
        }

        return map;
    }

    // 提前方法：设置相同的部分属性
    private void setProperty(MQModelUserEntity dbModelUser, MQPermissionEntity mqPermission
    , String type) {
        mqPermission.setUserId(dbModelUser.getId());
        mqPermission.setUserName(dbModelUser.getUserName());
        mqPermission.setCreateDate(DateUtil.format(new Date()));
        mqPermission.setUpdateDate("");
        mqPermission.setCreator(UserThreadLocalManager.getUser().getUsername());
        mqPermission.setModifier("");
        mqPermission.setPermissionType(type);
    }

    public List<MQModelOptionalUsersEntity> getOptionalModelUsers() {
        List<MQModelOptionalUsersEntity> optionalUsers = new ArrayList<>();

        try {

            if (!mongoTemplate.collectionExists(MqManageConstant.MQ_OPTIONAL_MODEL_USERS_COLLECTION) ||
            mongoTemplate.getCollection(MqManageConstant.MQ_OPTIONAL_MODEL_USERS_COLLECTION).countDocuments() == 0
            ){
                // 不存在集合，往集合中初始化文档数据
                dbInsert(MqManageConstant.site_PLACEHOLDER, MqManageConstant.MQ_LOGIN_USERNAME_RCS);
                dbInsert(MqManageConstant.site_PLACEHOLDER, MqManageConstant.MQ_LOGIN_USERNAME_MAPTOOL);
                dbInsert(MqManageConstant.site_PLACEHOLDER, MqManageConstant.MQ_LOGIN_USERNAME_CHARGER);
                dbInsert(MqManageConstant.site_PLACEHOLDER, MqManageConstant.MQ_LOGIN_USERNAME_PROXY);
            }

            optionalUsers = mongoTemplate.findAll(MQModelOptionalUsersEntity.class, MqManageConstant.MQ_OPTIONAL_MODEL_USERS_COLLECTION);

        }catch (Exception e){
            e.printStackTrace();
            optionalUsers.clear();
        }

        return optionalUsers;
    }

    /**
     * 集合中插入文档
     * @param placeholder
     * @param username
     */
    private void dbInsert(String placeholder, String username) {
        MQModelOptionalUsersEntity optionalUser = new MQModelOptionalUsersEntity();
        optionalUser.setPlaceholder(placeholder);
        optionalUser.setUserName(username);
        mongoTemplate.insert(optionalUser, MqManageConstant.MQ_OPTIONAL_MODEL_USERS_COLLECTION);
    }

    public Map<String, Object> delete(String modelUserId) {
        Map<String ,Object> map = new HashMap<>();

        try {

            if (!StringUtils.isEmpty(modelUserId)){

                // 1、删除 mq_permission 集合中文档数据
                mongoTemplate.remove(Query.query(Criteria.where("userId").is(modelUserId)),
                        MQModelUserEntity.class, MqManageConstant.MQ_PERMISSION_COLLECTION);
                // 2、删除 mq_model_user 集合中文档数据
                mongoTemplate.remove(Query.query(Criteria.where("_id").is(modelUserId)),
                        MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);

                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                map.put(MqManageConstant.KEY_MESSAGE, "删除权限模板用户角色成功");
            }else {
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");
            }

        }catch (Exception e){
            e.printStackTrace();
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "删除权限模板用户角色异常");
            return map;
        }

        return map;
    }

    public List<MQModelUserEntity> query(String modelId, String userName) {

        List<MQModelUserEntity> modelUsers = new ArrayList<>();

        try {

            if (userName != null){
                if (!StringUtils.isEmpty(userName) && !StringUtils.isEmpty(modelId)){
                    modelUsers = mongoTemplate.find(Query.query(Criteria.where("modelId").is(modelId).and("userName").is(userName)),
                            MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);
                }
            }else {
                // 查询模板下的所有用户角色
                if (!StringUtils.isEmpty(modelId)){
                    modelUsers = mongoTemplate.find(Query.query(Criteria.where("modelId").is(modelId)),
                            MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);
                }
            }

        }catch (Exception e){
            e.printStackTrace();
            modelUsers.clear();
        }

        return modelUsers;
    }


    /**
     * @param mqPermission
     * @return
     */
    public Map<String, Object> setModelUserPermission(MQPermissionEntity mqPermission) {

        Map<String ,Object> map = new HashMap<>();

        try {

            MQPermissionEntity permission = new MQPermissionEntity();
            Update update = new Update();

            // basic 权限设置
            if (mqPermission.getUserId() != null && mqPermission.getPermissionType() != null
            && mqPermission.getPermissionType().equals(MqManageConstant.PERMISSION_TYPE_BASIC)
            && mqPermission.getConfigure() != null){

                // 如果与集合中任一 vhost 不相同，那么新增一个 basic 权限
                Query queryBasic = Query.query(Criteria.where("vhost").is(mqPermission.getVhost()).and("userId").is(mqPermission.getUserId()).and("permissionType").is(MqManageConstant.PERMISSION_TYPE_BASIC));
                if (!mongoTemplate.exists(queryBasic, MqManageConstant.MQ_PERMISSION_COLLECTION)){
                    permission.setConfigure(mqPermission.getConfigure());

                    MQModelUserEntity modelUser = mongoTemplate.findOne(Query.query(Criteria.where("_id").is(mqPermission.getUserId())),
                            MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);

                    addPermission(mqPermission, permission, modelUser);
                }else {
                    // 否则，更新操作
                    update.set("configure", mqPermission.getConfigure());
                    updatePermission(mqPermission, update, queryBasic);
                }

                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                map.put(MqManageConstant.KEY_MESSAGE, "设置权限成功");
                return map;
            }

            // topic 权限设置
            if (mqPermission.getUserId() != null && mqPermission.getPermissionType() != null
                    && mqPermission.getPermissionType().equals(MqManageConstant.PERMISSION_TYPE_TOPIC)
            && mqPermission.getExchange() != null){

                // 如果与集合中任一 vhost与exchange组合 不相同，那么新增一个 topic 权限
                Query queryTopic = Query.query(Criteria.where("vhost").is(mqPermission.getVhost()).and("exchange").is(mqPermission.getExchange()).and("userId").is(mqPermission.getUserId()).and("permissionType").is(MqManageConstant.PERMISSION_TYPE_TOPIC));
                if (!mongoTemplate.exists(queryTopic, MqManageConstant.MQ_PERMISSION_COLLECTION)){
                    permission.setExchange(mqPermission.getExchange());

                    MQModelUserEntity modelUser = mongoTemplate.findOne(Query.query(Criteria.where("_id").is(mqPermission.getUserId())),
                            MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);

                    addPermission(mqPermission, permission, modelUser);
                }else {
                    // 否则，更新操作
                    update.set("exchange", mqPermission.getExchange());
                    updatePermission(mqPermission, update, queryTopic);
                }

                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                map.put(MqManageConstant.KEY_MESSAGE, "设置权限成功");
                return map;
            }

            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "请求体字段缺失");

        }catch (Exception e){
            e.printStackTrace();
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "设置权限异常");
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
    private void addPermission(MQPermissionEntity mqPermission, MQPermissionEntity permission
    , MQModelUserEntity modelUser) {
        permission.setUserId(mqPermission.getUserId());
        permission.setUserName(modelUser.getUserName());
        permission.setVhost(mqPermission.getVhost());
        permission.setWrite(mqPermission.getWrite());
        permission.setRead(mqPermission.getRead());

        permission.setCreateDate(DateUtil.format(new Date()));
        permission.setUpdateDate("");
        permission.setCreator(UserThreadLocalManager.getUser().getUsername());
        permission.setModifier("");

        permission.setPermissionType(mqPermission.getPermissionType());

        mongoTemplate.insert(permission, MqManageConstant.MQ_PERMISSION_COLLECTION);
    }

    // 清除权限集中某个权限
    public Map<String, Object> clearModelUserPermission(String permissionId) {

        Map<String ,Object> map = new HashMap<>();

        try {

            if (!StringUtils.isEmpty(permissionId)){
                Query query = Query.query(Criteria.where("_id").is(permissionId));
                if (mongoTemplate.exists(query, MqManageConstant.MQ_PERMISSION_COLLECTION)){
                    mongoTemplate.remove(query, MqManageConstant.MQ_PERMISSION_COLLECTION);
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                    map.put(MqManageConstant.KEY_MESSAGE, "权限清除成功");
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

    /**
     * 获取用户角色权限集合
     * 或者
     * 获取RabbitMQ用户权限集合
     * @param userId
     * @param permissionType
     * @return
     */
    public List<MQPermissionEntity> queryModelUserPermission(String userId, String permissionType) {

        List<MQPermissionEntity> permissions = new ArrayList<>();

        try {

            if (!StringUtils.isEmpty(userId)){
                if (permissionType != null){
                    if (!StringUtils.isEmpty(permissionType)){
                        Query query = Query.query(Criteria.where("userId").is(userId).and("permissionType").is(permissionType));
                        permissions = mongoTemplate.find(query, MQPermissionEntity.class,
                                MqManageConstant.MQ_PERMISSION_COLLECTION);
                    }
                }else {
                    Query query = Query.query(Criteria.where("userId").is(userId));
                    permissions = mongoTemplate.find(query, MQPermissionEntity.class,
                            MqManageConstant.MQ_PERMISSION_COLLECTION);
                }
            }

        }catch (Exception e){
            e.printStackTrace();
            permissions.clear();
        }

        return permissions;
    }
}
