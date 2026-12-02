package com.dao.sso.controller.manage;

import com.dao.interceptor.UserLoginToken;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQPermissionEntity;
import com.dao.sso.entity.MQUserEntity;
import com.dao.sso.service.MqUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @author imxiaoqi
 * @createDate 2019-7-24 11:20
 */
@RestController
@UserLoginToken
@RequestMapping(value = MqManageConstant.COMMON_PATH)
public class MqUserController {

    @Autowired
    private MqUserService mqUserService;

    private Logger logger = LoggerFactory.getLogger(MqUserController.class);

    /**
     * 查询所有创建了的mq用户、或根据用户id查询某一个用户的信息
     * @return
     */
    @RequestMapping(value = "/queryMqUsers", method = RequestMethod.GET)
    public List<MQUserEntity> queryMqUsers(@RequestParam(value = "id", required = false)String id){
        return mqUserService.queryMqUsers(id);
    }

    /**
     * 删除某个mq用户
     * @param userId
     * @return
     */
    @RequestMapping(value = "/deleteMqUser", method = RequestMethod.POST)
    public Map<String, Object> deleteMqUser(@RequestParam(value = "userId") String userId){
        return mqUserService.deleteMqUser(userId);
    }

    /**
     * 更新某个mq用户的密码
     * @param mqUserId
     * @param password
     * @param loginUpdated
     * @return
     */
    @RequestMapping(value = "/updateMqUserPassword", method = RequestMethod.POST)
    public Map<String, Object> updateMqUser(@RequestParam(value = "mqUserId") String mqUserId,
                                            @RequestParam(value = "password") String password,
                                            @RequestParam(value = "loginUpdated") boolean loginUpdated){
        return mqUserService.updateMqUserPassword(mqUserId, password, loginUpdated);
    }


    /**
     * 设置RabbitMQ用户权限
     * @param permission
     * @return
     */
    @PostMapping(value = "/setMqUserPermission", produces= MediaType.APPLICATION_JSON_UTF8_VALUE)
    public Map<String, Object> updateMqUserBasics(@RequestBody MQPermissionEntity permission){
        return mqUserService.setMqUserPermission(permission);
    }


    /**
     * 清除RabbitMQ用户权限
     * @param permissionId
     * @return
     */
    @RequestMapping(value = "/clearMqUserPermission", method = RequestMethod.POST)
    public Map<String, Object> clearModelUserPermission(@RequestParam(value = "permissionId") String permissionId){
        return mqUserService.clearMqUserPermission(permissionId);
    }

}
