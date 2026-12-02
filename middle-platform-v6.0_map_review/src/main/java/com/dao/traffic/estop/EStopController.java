package com.dao.traffic.estop;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.dto.PageResponseDTO;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.DaoPubCommonTopic;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.message.MessagePub;
import com.dao.traffic.estop.entity.*;
import com.dao.util.AssertUtils;
import com.dao.util.JsonUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 紧急停止功能
 */
@RestController
@Slf4j
@RequestMapping("/dao/eStop")
public class EStopController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private EStopService eStopService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private MessagePub messagePub;

    /**
     * 获取地图急停配置信息
     *
     * @return 急停配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/getEStops/{mapId}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<EStop>> getEStops(@PathVariable("mapId") String mapId) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(mapId,"mapId");
        List<EStop> eStops = eStopService.getEStops(mapId);
        return new ResponseEntity(eStops, HttpStatus.OK);
    }

    /**
     * 根据编码获取急停配置信息
     *
     * @param code 急停编码
     * @return 急停配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/getEStopByCode/{code}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EStop> getEStopByCode(@PathVariable("code") String code) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        EStop eStop = eStopService.getEStopByCode(code);
        return new ResponseEntity(eStop, HttpStatus.OK);
    }


    /**
     * 保存急停配置信息
     *
     * @param eStop 急停配置信息
     * @return 急停配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/saveEStop", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EStop> saveEStop(@RequestBody EStop eStop) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        eStop.setSiteId(siteId);
        eStop.setSendStopMsg(false);
        //保存急停操作日志
        eStopService.saveEStopLog(siteId, eStop, eStop.isActivated() ? LogType.SAVE_AND_ENABLE : LogType.SAVE, UserThreadLocalManager.getUserName());
        return new ResponseEntity(eStopService.saveEStop(eStop), HttpStatus.OK);
    }

    /**
     * 启用或禁用急停配置
     *
     * @param eStop 急停配置信息
     * @return 急停配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/changeStatus", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EStop> changeStatus(@RequestBody EStop eStop) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(eStop,"eStop");
        String userName = UserThreadLocalManager.getUserName();
        eStop.setSiteId(siteId);
        eStop.setSendStopMsg(false);

        List<EStop> mqEStopList = new ArrayList<>();
        if (null != eStop.getCode()) {
            EStop eStopInfo = eStopService.getEStopByCode(eStop.getCode());
            if (null != eStopInfo) {
                //保存急停操作日志
                eStopService.saveEStopLog(siteId, eStopInfo, eStop.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
                eStopInfo.setActivated(eStop.isActivated());
                eStopInfo.setUpdatedByUser(userName);
                eStopInfo.setIsSafe(false);
                eStopInfo.setSendStopMsg(false);
                //转换为json 格式发送
                mqEStopList.add(eStopInfo);
                rmsLogService.debug(siteId, "发送了急停状态改变通知{}", JsonUtils.toJson(mqEStopList));

                messagePub.sendString(JsonUtils.toJson(mqEStopList), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
                return new ResponseEntity(eStopService.saveEStop(eStopInfo), HttpStatus.OK);
            } else {
                throw new RMSException(ResultCode.FAILED.getCode(), "改变急停配置状态失败，传入的参数code为Null或者status为null");
            }
        } else if (null != eStop.getGroup()) {
            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
            List<EStop> eStopList = eStopService.getEStops(layout.getId());
            if (CollectionUtils.isNotEmpty(eStopList)) {
                for (EStop eStopInfo : eStopList) {
                    if (eStop.getGroup().equals(eStopInfo.getGroup())) {
                        //保存急停操作日志
                        eStopService.saveEStopLog(siteId, eStopInfo, eStop.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
                        eStopInfo.setActivated(eStop.isActivated());
                        eStopInfo.setUpdatedByUser(userName);
                        eStopInfo.setIsSafe(false);
                        eStopInfo.setSendStopMsg(false);
                        eStopService.saveEStop(eStopInfo);
                        mqEStopList.add(eStopInfo);
                    }
                }
                //转换为json 格式发送
                rmsLogService.debug(siteId, "发送了急停状态改变通知{}", JsonUtils.toJson(mqEStopList));

                messagePub.sendString(JsonUtils.toJson(mqEStopList), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
                return new ResponseEntity(eStop, HttpStatus.OK);
            } else {
                throw new RMSException(ResultCode.FAILED.getCode(), "改变急停配置状态失败，传入的参数code为Null或者status为null");
            }
        } else {
            if (null != eStop.getAreaCode()) {
                eStop.setEstopType(EStopType.Logic);
                eStop.setEstopMode(EStopMode.VehiclePathFinished);
                eStop.setSendStopMsg(false);
                eStop.setIsSafe(false);
                eStop.setUpdatedByUser(userName);
                eStop.setCode("Site"+siteId+ "Logic"+eStop.getAreaCode());
                //保存急停操作日志
                eStopService.saveEStopLog(siteId, eStop, eStop.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
            } else {
                eStop.setCode("Site"+siteId);
                eStop.setEstopType(EStopType.Site);
                eStop.setEstopMode(EStopMode.VehiclePathFinished);
                eStop.setSendStopMsg(false);
                eStop.setIsSafe(false);
                eStop.setUpdatedByUser(userName);
                //保存急停操作日志
                eStopService.saveEStopLog(siteId, eStop, eStop.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
            }
            mqEStopList.add(eStop);
            //转换为json 格式发送
            rmsLogService.debug(siteId, "发送了急停状态改变通知{}", JsonUtils.toJson(mqEStopList));
            messagePub.sendString(JsonUtils.toJson(mqEStopList), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
            return new ResponseEntity(eStopService.saveEStop(eStop), HttpStatus.OK);
        }
    }

    /**
     * 删除急停配置信息
     *
     * @param eStop 急停编码
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/removeEStop", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity removeEStop(@RequestBody EStop eStop) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(eStop,"eStop");
        if (null != eStop.getCode()) {
            eStopService.removeEStop(siteId, eStop.getCode());
        }
        if (null != eStop.getGroup() && null != eStop.getMapId()) {
            List<EStop> eStopList = eStopService.getEStops(eStop.getMapId());
            for (EStop eStop1 : eStopList) {
                if (null != eStop1 && eStop.getGroup().equals(eStop1.getGroup())) {
                    eStopService.removeEStop(siteId, eStop1.getCode());
                }
            }
        }

        //保存急停操作日志
        eStopService.saveEStopLog(siteId, eStop, LogType.REMOVE, UserThreadLocalManager.getUserName());

        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取Site急停操作日志
     *
     * @param pageParamDTO 查询参数
     *
     * @return 急停操作日志
     * @throws Exception
     */
    @RequestMapping(value = "/getEStopLogs", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResponseDTO<EStopLog>> getEStopLogs(@RequestBody EStopPageParamDTO pageParamDTO) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        PageResponseDTO<EStopLog> eStopLogs = eStopService.getEStopLogs(siteId, pageParamDTO);
        return new ResponseEntity(eStopLogs, HttpStatus.OK);
    }
}
