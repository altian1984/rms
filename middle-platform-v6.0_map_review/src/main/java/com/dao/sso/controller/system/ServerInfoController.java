package com.dao.sso.controller.system;

import com.dao.common.highavailable.HaServerChange;
import com.dao.common.log.RMSLogService;
import com.dao.init.DaoLock;
import com.dao.init.DaoLockDetailRepository;
import com.dao.init.DaoLockRepository;
import com.dao.init.SiteLockService;
import com.dao.interceptor.PassToken;
import com.dao.sso.entity.ServerInfo;
import com.dao.sso.service.ServerInfoService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Java系统监控测试类
 */
@RestController
@Slf4j
@RequestMapping("/dao/sso/serverInfo")
public class ServerInfoController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ServerInfoService serverInfoService;

    @Autowired
    private DaoLockDetailRepository daoLockDetailRepository;

    @Autowired
    private DaoLockRepository daoLockRepository;

    /**
     * 校验管理员类型是否超过授权证书限制
     *
     * @return
     */
    @RequestMapping(value = "/getServerInfo", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getServerInfo() throws Exception {
        List<ServerInfo> serverInfos = serverInfoService.getServerInfo();
        if (!CollectionUtils.isEmpty(serverInfos)) {

            long currentTime = System.currentTimeMillis();
            for (int i = 0; i < serverInfos.size(); i++) {
                serverInfos.get(i).setServerName("S" + i);
                if (null != serverInfos.get(i).getLastLockTime()) {
                    Long timeout = currentTime - serverInfos.get(i).getLastLockTime();
                    serverInfos.get(i).setHeartbeatTimeout(timeout.intValue());
                } else {
                    serverInfos.get(i).setHeartbeatTimeout(0);
                }
            }
        }
        return new ResponseEntity(serverInfos, HttpStatus.OK);
    }


    @PostMapping(value = "/updateServerInfo")
    public void updateServerInfo(@RequestBody ServerInfo serverInfo) throws Exception {
        serverInfoService.saveServerInfo(null, serverInfo.getServerName(), serverInfo.getCurrentUrl());
    }

    @RequestMapping(value = "/getHaServerChange", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getHaServerChange() throws Exception {
        List<HaServerChange> serverInfos = serverInfoService.getHaServerChange();
        return new ResponseEntity(serverInfos, HttpStatus.OK);
    }

    @PassToken
    @RequestMapping(value = "/getSystemLock", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getSystemLock() throws Exception {
        return new ResponseEntity(daoLockDetailRepository.findAll(), HttpStatus.OK);
    }

    @PassToken
    @RequestMapping(value = "/getCurrentSystemLock", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getCurrentSystemLock() throws Exception {
        DaoLock daoLock = daoLockRepository.findById(SiteLockService.SITE_LOCK).orElse(null);
        Map<String,Object> daoLockDetail = new HashMap<>();
        if(daoLock != null){
            try {
                daoLockDetail.put("ip",daoLock.getToken());
            }catch (Exception e){
                rmsLogService.error(null,"抢锁解析url失败:{}", Util.getExceptionInfo(e));
            }
        }
        return new ResponseEntity(daoLockDetail, HttpStatus.OK);
    }
}
