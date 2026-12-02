package com.dao.statistic.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.statistic.dto.DashboardDataDTO;
import com.dao.statistic.service.DashboardService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dashboard接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/dashboard")
public class DashboardController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private DashboardService dashboardService;

    /**
     * 查询仪表盘数据
     *
     * @return
     */
    @GetMapping(value = "/getInstrumentData", produces = MediaType.APPLICATION_JSON_VALUE)
    public DashboardDataDTO getInstrumentData(@RequestParam(required = false) String startTime, @RequestParam(required = false) String endTime) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return dashboardService.getInstrumentData(siteId,startTime,endTime);
    }
}
