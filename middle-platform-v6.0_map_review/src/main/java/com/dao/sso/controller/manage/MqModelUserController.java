package com.dao.sso.controller.manage;

import com.dao.interceptor.UserLoginToken;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQModelOptionalUsersEntity;
import com.dao.sso.entity.MQModelUserEntity;
import com.dao.sso.entity.MQPermissionEntity;
import com.dao.sso.service.MqModelUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 模板用户角色控制器
 * 没有 siteId 的概念
 */
@RestController
@UserLoginToken
@RequestMapping(value = MqManageConstant.COMMON_PATH)
public class MqModelUserController {

    @Autowired
    private MqModelUserService modelUserService;

    /**
     * 获取模板可选用户角色名
     * @return
     */
    @RequestMapping(value = "/getOptionalModelUsers", method = RequestMethod.GET)
    public List<MQModelOptionalUsersEntity> getOptionalModelUsers(){
        return modelUserService.getOptionalModelUsers();
    }

    /**
     * 权限模板新增一个用户角色
     * @param modelId
     * @param userName
     * @return
     */
    @RequestMapping(value = "/addModelUser", method = RequestMethod.POST)
    public Map<String, Object> addModelUser(@RequestParam(value = "modelId") String modelId,
                                        @RequestParam(value = "userName") String userName){
        return modelUserService.insert(modelId, userName);
    }

    /**
     * 权限模板删除一个用户角色
     * @param modelUserId
     * @return
     */
    @RequestMapping(value = "/deleteModelUser", method = RequestMethod.POST)
    public Map<String, Object> deleteModelUser(@RequestParam(value = "modelUserId") String modelUserId){
        return modelUserService.delete(modelUserId);
    }

    /**
     * 查询权限模板中所有的用户角色或者某一个用户角色
     * @param modelId
     * @param userName
     * @return
     */
    @RequestMapping(value = "/queryModelUser", method = RequestMethod.GET)
    public List<MQModelUserEntity> queryModelUser(@RequestParam(value = "modelId") String modelId,
                                                  @RequestParam(value = "userName", required = false) String userName){
        return modelUserService.query(modelId, userName);
    }

    /**
     * 设置权限模板中某个用户角色的权限（basic 或者 topic）
     * @param mqPermission
     * @return
     */
    @PostMapping(value = "/setModelUserPermission", produces= MediaType.APPLICATION_JSON_UTF8_VALUE)
    public Map<String, Object> setModelUserPermission(@RequestBody MQPermissionEntity mqPermission){
        return modelUserService.setModelUserPermission(mqPermission);
    }

    /**
     * 清除权限模板中某个用户角色中权限集中的某个权限（basic 或者 topic）
     * @param permissionId
     * @return
     */
    @RequestMapping(value = "/clearModelUserPermission", method = RequestMethod.POST)
    public Map<String, Object> clearModelUserPermission(@RequestParam(value = "permissionId") String permissionId){
        return modelUserService.clearModelUserPermission(permissionId);
    }

    /**
     * 查询权限模板中某个用户角色的所有权限集
     * 或者
     * 查询某个RabbitMQ用户的所有权限集
     * @param userId
     * @return
     */
    @RequestMapping(value = "/queryUserPermission", method = RequestMethod.GET)
    public List<MQPermissionEntity> queryModelUserPermission(@RequestParam(value = "userId") String userId,
                                                             @RequestParam(value = "permissionType", required = false) String permissionType){
        return modelUserService.queryModelUserPermission(userId, permissionType);
    }

}
