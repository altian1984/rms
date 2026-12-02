package com.dao.sso.service;


import com.alibaba.fastjson.JSONArray;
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

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MqInfoService {

    private Logger logger = LoggerFactory.getLogger(MqInfoService.class);

    @Autowired
    private MqManageConstant mqManageConstant;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private HttpUtil httpUtil;

    public JSONArray getVhosts() {
//        logger.info("root_path = " + mqManageConstant.MQ_HOST_PORT);
        return httpUtil.getVhostsOrExchanges(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_VHOSTS, "");
    }

    public JSONArray getVhostExchanges(String vhost) {
        return httpUtil.getVhostsOrExchanges(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_VHOST_EXCHANGES, vhost);
    }

    // 同步mq用户信息
    public Map<String, Object> syncUserInfo() {
        Map<String ,Object> map = new HashMap<>();

        try {

            // 先查询mq已经创建了但是未添加进数据库中的用户
            JSONArray arrayUsers = httpUtil.getUsers(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_USERS);
//        logger.info(">>>>>" + arrayUsers.toJSONString());
            for (int userIndex = 0;userIndex < arrayUsers.size(); userIndex++){
                String username = arrayUsers.getJSONObject(userIndex).getString("name");
                String tags = arrayUsers.getJSONObject(userIndex).getString("tags");

                if (!mongoTemplate.exists(Query.query(Criteria.where("userName").is(username)), MqManageConstant.MQ_USER_COLLECTION)){

                    // 默认的guest用户不做添加
                    if (!username.equals("guest")){
                        // 将mq查询存在，但是数据库中不存在的用户添加到数据库中
                        MQUserEntity mqUserEntity = new MQUserEntity();
                        mqUserEntity.setCreator(UserThreadLocalManager.getUser().getUsername());
                        mqUserEntity.setModifier("");
                        // password 只有创建者才知道，故先设置为空，同时也将siteId设为空，因为这里也是未知的
                        mqUserEntity.setPassword("");
                        mqUserEntity.setSiteId("");
                        mqUserEntity.setUserName(username);
                        mqUserEntity.setCreateDate(DateUtil.format(new Date()));
                        mqUserEntity.setUpdateDate("");
                        mqUserEntity.setTags(tags);
                        // 添加数据到mq用户集合中
                        try {
                            mongoTemplate.insert(mqUserEntity, MqManageConstant.MQ_USER_COLLECTION);
                        }catch (Exception e){
                            e.printStackTrace();
                        }

                        // 将mq用户信息数据添加进 mq_permission 集合中
                        MQUserEntity mqUser = mongoTemplate.findOne(Query.query(Criteria.where("userName").is(username)),
                                MQUserEntity.class, MqManageConstant.MQ_USER_COLLECTION);
                        addMqUserPermission(username, mqUser);


                    }

                }else{
                    // 将mq查询后在数据库中存在的用户做更新操作（目前就是权限的更新：如果通过mq页面改完某个用户的权限后也同步更新到数据库中去）

                    Update update = new Update();
                    update.set("updateDate",DateUtil.format(new Date()));// 同步时间
                    update.set("modifier", UserThreadLocalManager.getUser().getUsername());
//                    getMqUserPermission(userBasics, userTopics, username);
                    update.set("tags", tags);// tags
                    mongoTemplate.updateFirst(Query.query(Criteria.where("userName").is(username)),
                            update, MqManageConstant.MQ_USER_COLLECTION);

                    MQUserEntity dbUserEntity = mongoTemplate.findOne(Query.query(Criteria.where("userName").is(username)),
                            MQUserEntity.class, MqManageConstant.MQ_USER_COLLECTION);
                    String user_name = dbUserEntity.getUserName();

                    // 先删除集合中原文档数据，再添加mq用户自带的所有权限，也就等价于更新
                    mongoTemplate.remove(Query.query(Criteria.where("userName").is(username)), MqManageConstant.MQ_PERMISSION_COLLECTION);
                    updateMqUserPermission(user_name, dbUserEntity);

                }
            }

            // 数据库中存在的用户，但是mq前台页面中不存在的用户，同步的时候也需要将数据库中该用户删除
            // 该操作是为了是数据库和mq前台页面的用户信息一致。注意该步代码逻辑需要放到这里实现

            // 1、获取数据库中所有的用户
            List<MQUserEntity> dbUsers = mongoTemplate.findAll(MQUserEntity.class, MqManageConstant.MQ_USER_COLLECTION);
            // 2、获取mq前台页面上所有存在的用户
            JSONArray arrayMqUsers = httpUtil.getUsers(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_USERS);
            // 3、遍历两个集合将数据库中多余的用户删除，使用用户信息相一致
            for (int dbUserIndex = 0;dbUserIndex < dbUsers.size();dbUserIndex++){
                String dbUserName = dbUsers.get(dbUserIndex).getUserName();
                String dbUserId = dbUsers.get(dbUserIndex).getId();
                boolean dbUserIsSpare = true;
                for (int mqUserIndex = 0;mqUserIndex < arrayMqUsers.size(); mqUserIndex++){
                    String mqUserName = arrayMqUsers.getJSONObject(mqUserIndex).getString("name");
                    if (mqUserName.equals(dbUserName)){
                        dbUserIsSpare = false;
                    }
                }
                if (dbUserIsSpare){

                    // 1、先删除 mq_permission 集合中的用户权限文档数据
                    mongoTemplate.remove(Query.query(Criteria.where("userId").is(dbUserId)), MqManageConstant.MQ_PERMISSION_COLLECTION);
                    // 2、再从 mq_user 集合中删除该用户文档数据
                    mongoTemplate.remove(Query.query(Criteria.where("_id").is(dbUserId)),
                            MqManageConstant.MQ_USER_COLLECTION);
                }
            }


            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_SUCCESS);
            map.put(MqManageConstant.KEY_MESSAGE, "同步用户信息成功");

        }catch (Exception e){
            e.printStackTrace();
            map.put(MqManageConstant.KEY_CODE, MqManageConstant.CODE_FAILED);
            map.put(MqManageConstant.KEY_MESSAGE, "同步用户信息出现异常");
        }


        return map;
    }

    // 提取方法
    private void addMqUserPermission(String username, MQUserEntity mqUser){
        // 获取mq用户的basic权限
        JSONArray arrayBasics = httpUtil.getUserPermissions(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_USER_BASICS, username);
//                    logger.info("用户" + username + "的basics = " + arrayBasics.toJSONString());

        String user_id = mqUser.getId();
        String user_name = mqUser.getUserName();

        if (arrayBasics.size() != 0){
            for (int basicIndex = 0;basicIndex < arrayBasics.size();basicIndex++){
                MQPermissionEntity permissionBasic = new MQPermissionEntity();
                permissionBasic.setUserId(user_id);
                permissionBasic.setUserName(user_name);
                permissionBasic.setVhost(arrayBasics.getJSONObject(basicIndex).getString("vhost"));
                permissionBasic.setConfigure(arrayBasics.getJSONObject(basicIndex).getString("configure"));
                permissionBasic.setWrite(arrayBasics.getJSONObject(basicIndex).getString("write"));
                permissionBasic.setRead(arrayBasics.getJSONObject(basicIndex).getString("read"));

                permissionBasic.setCreateDate(DateUtil.format(new Date()));
                permissionBasic.setUpdateDate("");
                permissionBasic.setCreator(UserThreadLocalManager.getUser().getUsername());
                permissionBasic.setModifier("");
                permissionBasic.setPermissionType(MqManageConstant.PERMISSION_TYPE_BASIC);
                // mq_permission 集合新增文档操作
                mongoTemplate.insert(permissionBasic, MqManageConstant.MQ_PERMISSION_COLLECTION);
            }
        }

        // 获取mq用户的topic权限
        JSONArray arrayTopics = httpUtil.getUserPermissions(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_USER_TOPICS, username);
//                    logger.info("用户" + username + "的topics = " + arrayTopics.toJSONString());
        if (arrayTopics.size() != 0){
            for (int topicIndex = 0;topicIndex < arrayTopics.size();topicIndex++){
                MQPermissionEntity permissionTopic = new MQPermissionEntity();
                permissionTopic.setUserId(user_id);
                permissionTopic.setUserName(user_name);
                permissionTopic.setVhost(arrayTopics.getJSONObject(topicIndex).getString("vhost"));
                permissionTopic.setExchange(arrayTopics.getJSONObject(topicIndex).getString("exchange"));
                permissionTopic.setWrite(arrayTopics.getJSONObject(topicIndex).getString("write"));
                permissionTopic.setRead(arrayTopics.getJSONObject(topicIndex).getString("read"));

                permissionTopic.setCreateDate(DateUtil.format(new Date()));
                permissionTopic.setUpdateDate("");
                permissionTopic.setCreator(UserThreadLocalManager.getUser().getUsername());
                permissionTopic.setModifier("");
                permissionTopic.setPermissionType(MqManageConstant.PERMISSION_TYPE_TOPIC);
                // mq_permission 集合新增文档操作
                mongoTemplate.insert(permissionTopic, MqManageConstant.MQ_PERMISSION_COLLECTION);
            }
        }
    }

    // 提取方法
    private void updateMqUserPermission(String username, MQUserEntity mqUser){
        // 获取mq用户的basic权限
        JSONArray arrayBasics = httpUtil.getUserPermissions(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_USER_BASICS, username);
//                    logger.info("用户" + username + "的basics = " + arrayBasics.toJSONString());

        String user_id = mqUser.getId();
        String user_name = mqUser.getUserName();

        if (arrayBasics.size() != 0){
            for (int basicIndex = 0;basicIndex < arrayBasics.size();basicIndex++){
                MQPermissionEntity permissionBasic = new MQPermissionEntity();
                permissionBasic.setUserId(user_id);
                permissionBasic.setUserName(user_name);
                permissionBasic.setVhost(arrayBasics.getJSONObject(basicIndex).getString("vhost"));
                permissionBasic.setConfigure(arrayBasics.getJSONObject(basicIndex).getString("configure"));
                permissionBasic.setWrite(arrayBasics.getJSONObject(basicIndex).getString("write"));
                permissionBasic.setRead(arrayBasics.getJSONObject(basicIndex).getString("read"));

                permissionBasic.setCreateDate(mqUser.getCreateDate());
                permissionBasic.setUpdateDate(DateUtil.format(new Date()));
                permissionBasic.setCreator(mqUser.getCreator());
                permissionBasic.setModifier(UserThreadLocalManager.getUser().getUsername());
                permissionBasic.setPermissionType(MqManageConstant.PERMISSION_TYPE_BASIC);
                // mq_permission 集合新增文档操作
                mongoTemplate.insert(permissionBasic, MqManageConstant.MQ_PERMISSION_COLLECTION);
            }
        }

        // 获取mq用户的topic权限
        JSONArray arrayTopics = httpUtil.getUserPermissions(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_USER_TOPICS, username);
//                    logger.info("用户" + username + "的topics = " + arrayTopics.toJSONString());
        if (arrayTopics.size() != 0){
            for (int topicIndex = 0;topicIndex < arrayTopics.size();topicIndex++){
                MQPermissionEntity permissionTopic = new MQPermissionEntity();
                permissionTopic.setUserId(user_id);
                permissionTopic.setUserName(user_name);
                permissionTopic.setVhost(arrayTopics.getJSONObject(topicIndex).getString("vhost"));
                permissionTopic.setExchange(arrayTopics.getJSONObject(topicIndex).getString("exchange"));
                permissionTopic.setWrite(arrayTopics.getJSONObject(topicIndex).getString("write"));
                permissionTopic.setRead(arrayTopics.getJSONObject(topicIndex).getString("read"));

                permissionTopic.setCreateDate(mqUser.getCreateDate());
                permissionTopic.setUpdateDate(DateUtil.format(new Date()));
                permissionTopic.setCreator(mqUser.getCreator());
                permissionTopic.setModifier(UserThreadLocalManager.getUser().getUsername());
                permissionTopic.setPermissionType(MqManageConstant.PERMISSION_TYPE_TOPIC);
                // mq_permission 集合新增文档操作
                mongoTemplate.insert(permissionTopic, MqManageConstant.MQ_PERMISSION_COLLECTION);
            }
        }
    }

}
