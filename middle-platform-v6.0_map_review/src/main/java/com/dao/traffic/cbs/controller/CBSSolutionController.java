package com.dao.traffic.cbs.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.model.path.LockPriority;
import com.dao.traffic.cbs.CBSData;
import com.dao.traffic.cbs.model.CBSSolution;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Mireille
 * @date 2025 09
 */
@Slf4j
@RestController
@RequestMapping("/dao/traffic/cbs")
public class CBSSolutionController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    // 获取解决方案
    @GetMapping(value = "/get-solution", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CBSSolution> getCBSSolution(@RequestParam("id") String solutionId) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId, scene);

        CBSSolution cbsSolution = CBSData.cbsSolutionMap.get(solutionId);
        return ResponseEntity.ok(cbsSolution);
    }


}
