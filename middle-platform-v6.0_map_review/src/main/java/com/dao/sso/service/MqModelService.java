package com.dao.sso.service;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQModelEntity;
import com.dao.sso.entity.MQModelUserEntity;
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
public class MqModelService{

    @Autowired
    private MqManageConstant mqManageConstant;

    private Logger logger = LoggerFactory.getLogger(MqModelService.class);

    @Autowired
    private MongoTemplate mongoTemplate;


    /**
     * 根据模板名称查询集合中是否存在给定条件的文档
     * @param modelName 模板名称
     * @return true 表示存在、false 表示不存在
     */
    public boolean documentExistWithName(String modelName) {

        Query query = Query.query(Criteria.where("modelName").is(modelName));
        if (mongoTemplate.exists(query, MqManageConstant.MQ_MODEL_COLLECTION)){
//            logger.info("集合中已经存在该文档");
            return true;
        }else {
//            logger.info("集合中不存在该文档");
            return false;
        }
    }

    /**
     * 往集合中新增文档
     * @param modelEntity
     * @param collection
     * @return true 表示新增成功、false 表示新增失败了
     */
    public boolean insertOk(MQModelEntity modelEntity, String collection) {
        try {
            mongoTemplate.insert(modelEntity, collection);
            return true;
        }catch (Exception e){
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 替换一个字符串中所有占位符为相对应的siteId
     * @param source 字符串源
     * @param strNew 替换的内容
     */
    private String replaceAllPlaceHolder(String source, String strNew){
        return source.replaceAll(MqManageConstant.site_PLACEHOLDER, strNew);
    }

    /**
     * 新增权限模板文档
     * @param modelName
     */
    public Map<String, Object> insert(String modelName) {

        Map<String, Object> map = new HashMap<>();

        if (!StringUtils.isEmpty(modelName)){

            // 创建模板实体，保存数据用
            MQModelEntity modelEntity = new MQModelEntity();
            modelEntity.setModelName(modelName);
            modelEntity.setCreateDate(DateUtil.format(new Date()));
            modelEntity.setUpdateDate("");
            modelEntity.setCreator(UserThreadLocalManager.getUser().getUsername());
            modelEntity.setModifier("");

            // 数据库保存模板数据

            if (mongoTemplate.collectionExists(MqManageConstant.MQ_MODEL_COLLECTION)){
                if (mongoTemplate.getCollection(MqManageConstant.MQ_MODEL_COLLECTION).countDocuments() == 0) {
                    // 集合存在但是没有文档 这时直接往集合中添加文档
//                    logger.info("集合中文档数量为 0 ");

                    insertDocument(modelEntity, map);
                }else{
//                    logger.info("集合中文档数量大于 0 ");

                    // 集合中存在文档，校验文档中的模板名称
                    if (documentExistWithName(modelName)){
                        map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                        map.put(MqManageConstant.KEY_MESSAGE, "已经存在以模板名称命名的权限模板");// 已经存在以模板名称命名的权限模板
                    }else {
                        // 不存在同名的模板，可以作新增操作
                        insertDocument(modelEntity, map);
                    }

                }
            }else{
                // 数据库中没有该集合，这时会新建集合并添加文档
                insertDocument(modelEntity, map);
            }

        }else {

            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");// 请求参数的值为空

        }

        return map;
    }

    private void insertDocument(MQModelEntity modelEntity, Map<String, Object> map) {
        if (insertOk(modelEntity, MqManageConstant.MQ_MODEL_COLLECTION)){
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
            map.put(MqManageConstant.KEY_MESSAGE, "添加权限模板成功");// 添加权限模板成功
        }else{
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "插入数据出现异常");// 其他
        }
    }

    /**
     * 根据主键删除某个文档
     * @param modelId 模板文档中的主键
     */
    public Map<String, Object> delete(String modelId) {

        Map<String, Object> map = new HashMap<>();

        if (!StringUtils.isEmpty(modelId)){
            try {
                Query queryModelUsers = Query.query(Criteria.where("modelId").is(modelId));

                // 1、删除模板下用户角色的权限集合中的文档数据
                List<MQModelUserEntity> modelUsers = mongoTemplate.find(queryModelUsers,
                        MQModelUserEntity.class, MqManageConstant.MQ_MODEL_USER_COLLECTION);
                for (int i = 0;i < modelUsers.size();i++){
                    String userId = modelUsers.get(i).getId();
                    Query queryPermission = Query.query(Criteria.where("userId").is(userId));
                    mongoTemplate.remove(queryPermission, MqManageConstant.MQ_PERMISSION_COLLECTION);
                }

                // 2、删除权限模板下的用户角色集合中的文档数据

                if (mongoTemplate.exists(queryModelUsers,MqManageConstant.MQ_MODEL_USER_COLLECTION)){
                    mongoTemplate.remove(queryModelUsers, MqManageConstant.MQ_MODEL_USER_COLLECTION);
                }

                // 3、删除权限模板集合中的文档数据
                Query query = Query.query(Criteria.where("_id").is(modelId));
                if (mongoTemplate.exists(query, MqManageConstant.MQ_MODEL_COLLECTION)){
                    mongoTemplate.remove(query, MqManageConstant.MQ_MODEL_COLLECTION);
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                    map.put(MqManageConstant.KEY_MESSAGE, "删除权限模板成功");// 删除权限模板成功
                }else {
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "模板不存在或已删除");// 模板不存在或已删除
                }
            }catch (Exception e){
                e.printStackTrace();
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "删除数据出现异常");// 其他
            }
        }else {
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");// 请求参数的值为空
        }

        return map;

    }

    /**
     * 查询所有的模板信息或者是根据模板id查某一个模板信息
     * @param id
     */
    public List<MQModelEntity> query(String id) {

        // 测试yml文件属性值读取
//        logger.info("yml username = " + mqManageConstant.MQ_USERNAME );
//        logger.info("yml password = " + mqManageConstant.MQ_PASSWORD );

        List<MQModelEntity> models = new ArrayList<>();

        if (id != null){// 传了id这个参数
//            logger.info("带模板id参数");
            Query query = Query.query(Criteria.where("_id").is(id));
            if (!id.isEmpty() && mongoTemplate.exists(query, MqManageConstant.MQ_MODEL_COLLECTION)){
                models = mongoTemplate.find(query, MQModelEntity.class, MqManageConstant.MQ_MODEL_COLLECTION);
            }
        }else {// 没传id这个参数 - 查询所有模板
//            logger.info("不带模板id参数");
            if (mongoTemplate.collectionExists(MqManageConstant.MQ_MODEL_COLLECTION)){
                models =  mongoTemplate.findAll(MQModelEntity.class, MqManageConstant.MQ_MODEL_COLLECTION);
            }
        }

        return models;

    }

    /**
     * 修改权限模板，只修改模板名称
     * @param modelId
     * @param modelName
     * @return
     */
    public Map<String, Object> update(String modelId, String modelName) {

        Map<String, Object> map = new HashMap<>();

        if (!StringUtils.isEmpty(modelName) && !StringUtils.isEmpty(modelId)){

            // 获取存在于数据库中的模板数据
            MQModelEntity dbModelEntity = mongoTemplate.findOne(Query.query(Criteria.where("_id").is(modelId)),
                    MQModelEntity.class, MqManageConstant.MQ_MODEL_COLLECTION);

            if (!dbModelEntity.getModelName().equals(modelName)){

                // 模板修改名称后，看看是否和其他模板相同
                if (mongoTemplate.exists(Query.query(Criteria.where("_id").ne(modelId)
                        .and("modelName").is(modelName)),MqManageConstant.MQ_MODEL_COLLECTION)){
//                    logger.info("模板修改名称后，与另外的模板名称相冲突");
                    // 修改后模板名称相同，则不允许修改
                    map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                    map.put(MqManageConstant.KEY_MESSAGE, "模板名称已经存在");
                    return map;
                }
            }

            try {
                Query query = Query.query(Criteria.where("_id").is(modelId));

                Update update = new Update();
                update.set("modelName", modelName);
                update.set("updateDate", DateUtil.format(new Date()));
                update.set("modifier", UserThreadLocalManager.getUser().getUsername());

                mongoTemplate.updateFirst(query, update, MqManageConstant.MQ_MODEL_COLLECTION);

                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
                map.put(MqManageConstant.KEY_MESSAGE, "修改权限模板成功");
            }catch (Exception e){
                e.printStackTrace();
                map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
                map.put(MqManageConstant.KEY_MESSAGE, "修改数据出现异常");
            }

        }else {
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "请求参数的值为空");
        }

        return map;
    }
}
