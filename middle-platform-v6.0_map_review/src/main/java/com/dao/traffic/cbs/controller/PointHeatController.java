package com.dao.traffic.cbs.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.load.LoadService;
import com.dao.mapc.TMap;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.orderpool.TaskOrderService;
import com.dao.scene.custom.CustomTaskService;
import com.dao.station.StationService;
import com.dao.station.StationTask;
import com.dao.statistic.service.LoadReportService;
import com.dao.task.TaskService;
import com.dao.traffic.cbs.CBSData;
import com.dao.traffic.cbs.CBSManager;
import com.dao.traffic.cbs.dto.SitePointHeatDTO;
import com.dao.translate.I18nService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2025/5/28 16:24
 */
@Slf4j
@RestController
@RequestMapping("/dao/traffic/pointHeat")
public class PointHeatController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private I18nService i18nService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private TaskOrderService taskOrderService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private LoadReportService loadReportService;

    /**
     * 获取点位热度
     *
     */
    @GetMapping(value = "getPointHeat", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SitePointHeatDTO> getStationTaskPool() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        SitePointHeatDTO sitePointHeatDTO = CBSData.sitePointHeatDTOMap.computeIfAbsent(siteId, key -> new SitePointHeatDTO());
        return new ResponseEntity<>(sitePointHeatDTO, HttpStatus.OK);
    }

}
