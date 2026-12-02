package com.dao.resource.service;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/dao/random")
public class RandomController {

    private static final int HEAVYDRIVEPATH = 1;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    @RequestMapping(value = "/saveRandomParam", method = RequestMethod.POST)
    public Map<Integer, List<RandomParam>> saveRandomParam(@RequestBody List<RandomParam> randomParamList) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        if (CollectionUtils.isEmpty(randomParamList)) {
            randomParamList = RadomUtil.getRandomParamList();
        }
        RadomUtil.randomParamMap.put(siteId, randomParamList);
        return RadomUtil.randomParamMap;
    }


}
