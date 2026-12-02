package com.dao.sso.controller.manage;

import com.alibaba.fastjson.JSONArray;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.service.MqInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 通过mq管理接口，获取mq网页上的所有虚拟主机信息和交换机信息，然后再返回给客户端这些信息
 *
 * 还有mq用户信息同步到数据库中
 */

@RestController
@UserLoginToken
@RequestMapping(value = MqManageConstant.COMMON_PATH)
public class MqInfoController {

    @Autowired
    private MqInfoService mqInfoService;

    private Logger logger = LoggerFactory.getLogger(MqInfoController.class);

    @RequestMapping(value = "/getVhosts", method = RequestMethod.GET)
    private JSONArray getVhosts(){
        return mqInfoService.getVhosts();
    }

    @RequestMapping(value = "/getVhostExchanges", method = RequestMethod.GET)
    private JSONArray getExchanges(@RequestParam(value = "vhost")String vhost){
        return mqInfoService.getVhostExchanges(vhost);
    }

    @RequestMapping(value = "/syncUserInfo", method = RequestMethod.GET)
    private Map<String, Object> syncUserInfo(){
        return mqInfoService.syncUserInfo();
    }

}
