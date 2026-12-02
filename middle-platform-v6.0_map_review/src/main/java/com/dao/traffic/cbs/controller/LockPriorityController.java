package com.dao.traffic.cbs.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.model.path.LockPriority;
import com.dao.traffic.cbs.CBSData;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Jie.Tan
 * @date 2025/6/26 23:21
 */
@Slf4j
@RestController
@RequestMapping("/dao/traffic/lock-priority")
public class LockPriorityController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    // 获取锁格优先级
    @GetMapping(value = "/get", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LockPriority> getLockPriority() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId, scene);

        LockPriority lockPriority = CBSData.lockPriorityMap.get(siteId);
        return ResponseEntity.ok(lockPriority);
    }

}
