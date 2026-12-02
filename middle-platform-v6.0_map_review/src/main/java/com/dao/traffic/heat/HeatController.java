package com.dao.traffic.heat;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.template.service.FormTemplateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author：wangrifeng
 * @date: 2020/6/3
 */
@RestController
@Slf4j
@RequestMapping("/dao/heat")
public class HeatController {


    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private HeatService heatService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    @Autowired
    private MatrixMapService mapService;

    @GetMapping("/getHeatMap")
    public List<HeatDTO> getHeatMap(@RequestParam("type") String type, @RequestParam("startTime") String startTime, @RequestParam("startTime") String endTime) {
        List<HeatDTO> getVehiclesStopCellHeats = new ArrayList<>();
        if ("COST_HEAT".equalsIgnoreCase(type)) {
            Integer siteId = SiteIdThreadLocalManager.getSiteId();

            Double costBase = formTemplateService.getParamValue(siteId, "All", "costBase", 1.01);

            Integer maxStopCost = formTemplateService.getParamValue(siteId, "All", "maxStopCost", 1000000);

            Integer minStopCost = formTemplateService.getParamValue(siteId, "All", "minStopCost", 3000);

            Integer functionMultiplier = formTemplateService.getParamValue(siteId, "All", "functionMultiplier", 40000);

            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
            if (null != layout) {
                getVehiclesStopCellHeats = heatService.getVehiclesStopCellHeats(siteId, costBase, functionMultiplier, minStopCost, maxStopCost, layout.getSysCellMap());

            }
        }

        return getVehiclesStopCellHeats;

    }

    @GetMapping("/getStopCosts")
    public Map<String, Double> getStopCosts() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();

        Double costBase = formTemplateService.getParamValue(siteId, "All", "costBase", 1.01);

        Integer maxStopCost = formTemplateService.getParamValue(siteId, "All", "maxStopCost", 1000000);

        Integer minStopCost = formTemplateService.getParamValue(siteId, "All", "minStopCost", 3000);

        Integer functionMultiplier = formTemplateService.getParamValue(siteId, "All", "functionMultiplier", 40000);

        return heatService.getVehiclesStopCellCosts(siteId, costBase, maxStopCost, functionMultiplier, minStopCost);

    }
}
