package com.dao.station;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.station.AutoTaskConfig;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.message.MessagePub;
import com.dao.util.AssertUtils;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/dao/station")
public class StationPluginController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private StationAutoTaskConfigRepository stationAutoTaskConfigRepository;


    /**
     * 模拟器自动呼叫货架去工作站
     *
     * @param stationCallDTO
     * @return
     */
    @RequestMapping(value = "/autoCallLoadToWorkstation", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity autoCallPod(@RequestBody Map<String,Object> stationCallDTO) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String stationType = String.valueOf(stationCallDTO.get("stationType"));
        StationProxyService stationProxyService = SpringUtil.getBean(Constant.STATION_PROXY+ stationType, StationProxyService.class);
        stationProxyService.saveAutoCall(siteId,stationCallDTO);
        return new ResponseEntity<>(stationCallDTO, HttpStatus.OK);
    }

    /**
     * 模拟器自动呼叫货架去工作站
     *
     * @param stationCallDTO
     * @return
     */
    @RequestMapping(value = "/autoCallLoadToWorkstations", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity autoCallPods(@RequestBody Map<String,Object> stationCallDTO) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String stationType = String.valueOf(stationCallDTO.get("stationType"));
        StationProxyService stationProxyService = SpringUtil.getBean(Constant.STATION_PROXY+ stationType, StationProxyService.class);
        stationProxyService.saveAutoCall(siteId,stationCallDTO);
        return new ResponseEntity<>(stationCallDTO, HttpStatus.OK);
    }

    /**
     * 获取自动呼叫的参数
     */
    @RequestMapping(value = "/getAutoTaskConfig", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public AutoTaskConfig getAutoTaskConfig(@RequestParam String stationType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        Layout map = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (null == map) {
            throw new RMSException(ResultCode.FAILED.getCode(), "platform.exception.task.noActiveMap");
        }

//        autoCallPodToWorkstationService.callAndRelease(siteId);
        return stationAutoTaskConfigRepository.getAutoTaskConfig(Util.createId(siteId,map.getId(),stationType));
    }

    /**
     * 获取工作站绑定的货架
     *
     * @param stationCode
     * @return
     */
    @RequestMapping(value = "/getInTransitStationTask/{stationCode}/{stationType}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Integer> getInTransitStationTask(@PathVariable String stationCode, @PathVariable String stationType) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        int quantity = 0;
        if (null != stationCode) {
            StationProxyService stationProxyService = SpringUtil.getBean(Constant.STATION_PROXY+ stationType, StationProxyService.class);
            quantity = stationProxyService.getStationTask(siteId, stationCode);
        }
        return new ResponseEntity<>(quantity, HttpStatus.OK);
    }
}
