package com.dao.sso.controller.manage;

import com.dao.interceptor.UserLoginToken;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.service.MqCreateModelUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 根据权限模板创建模板中所有存在的mq用户
 */
@RestController
@UserLoginToken
@RequestMapping(value = MqManageConstant.COMMON_PATH)
public class MqCreateModelUsersController {

    @Autowired
    private MqCreateModelUserService createModelUserService;

    @RequestMapping(value = "/createModelUsers", method = RequestMethod.POST)
    public Map<String, Object> createModelUsers(@RequestParam(value = "siteId") String siteId,
                                                @RequestParam(value = "modelId") String modelId){
        return createModelUserService.createUsers(siteId, modelId);
    }

}
