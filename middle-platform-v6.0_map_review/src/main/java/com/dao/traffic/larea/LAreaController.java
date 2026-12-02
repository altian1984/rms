package com.dao.traffic.larea;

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
import com.dao.traffic.area.entity.LArea;
import com.dao.traffic.estop.entity.*;
import com.dao.traffic.larea.entity.LAreaLog;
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
 * 紧区域止功能
 */
@RestController
@Slf4j
@RequestMapping("/dao/lArea")
public class LAreaController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private LAreaService lAreaService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private MessagePub messagePub;

    /**
     * 获取地图区域配置信息
     *
     * @return 区域配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/getLAreas/{mapId}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LArea>> getLAreas(@PathVariable("mapId") String mapId) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(mapId,"mapId");
        List<LArea> lAreas = lAreaService.getLAreas(mapId);
        return new ResponseEntity(lAreas, HttpStatus.OK);
    }

    /**
     * 根据编码获取区域配置信息
     *
     * @param code 区域编码
     * @return 区域配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/getLAreaByCode/{code}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LArea> getLAreaByCode(@PathVariable("code") String code) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        LArea lArea = lAreaService.getLAreaByCode(code);
        return new ResponseEntity(lArea, HttpStatus.OK);
    }


    /**
     * 保存区域配置信息
     *
     * @param lArea 区域配置信息
     * @return 区域配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/saveLArea", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LArea> saveLArea(@RequestBody LArea lArea) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        lArea.setSiteId(siteId);
        lArea.setSendMsg(false);
        //保存区域操作日志
        lAreaService.saveLAreaLog(siteId, lArea, lArea.isActivated() ? LogType.SAVE_AND_ENABLE : LogType.SAVE, UserThreadLocalManager.getUserName());
        return new ResponseEntity(lAreaService.saveLArea(lArea), HttpStatus.OK);
    }

    /**
     * 启用或禁用区域配置
     *
     * @param lArea 区域配置信息
     * @return 区域配置信息
     * @throws Exception
     */
    @RequestMapping(value = "/changeStatus", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LArea> changeStatus(@RequestBody LArea lArea) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(lArea,"lArea");
        String userName = UserThreadLocalManager.getUserName();
        lArea.setSiteId(siteId);
        lArea.setSendMsg(false);

        List<LArea> mqLAreaList = new ArrayList<>();
        if (null != lArea.getCode()) {
            LArea lAreaInfo = lAreaService.getLAreaByCode(lArea.getCode());
            if (null != lAreaInfo) {
                //保存区域操作日志
                lAreaService.saveLAreaLog(siteId, lAreaInfo, lArea.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
                lAreaInfo.setActivated(lArea.isActivated());
                lAreaInfo.setUpdatedByUser(userName);
                lAreaInfo.setSendMsg(false);
                //转换为json 格式发送
                mqLAreaList.add(lAreaInfo);
                rmsLogService.debug(siteId, "发送了区域状态改变通知{}", JsonUtils.toJson(mqLAreaList));

                messagePub.sendString(JsonUtils.toJson(mqLAreaList), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
                return new ResponseEntity(lAreaService.saveLArea(lAreaInfo), HttpStatus.OK);
            } else {
                throw new RMSException(ResultCode.FAILED.getCode(), "改变区域配置状态失败，传入的参数code为Null或者status为null");
            }
        } else if (null != lArea.getGroup()) {
            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
            List<LArea> lAreaList = lAreaService.getLAreas(layout.getId());
            if (CollectionUtils.isNotEmpty(lAreaList)) {
                for (LArea lAreaInfo : lAreaList) {
                    if (lArea.getGroup().equals(lAreaInfo.getGroup())) {
                        //保存区域操作日志
                        lAreaService.saveLAreaLog(siteId, lAreaInfo, lArea.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
                        lAreaInfo.setActivated(lArea.isActivated());
                        lAreaInfo.setUpdatedByUser(userName);
                        lAreaInfo.setSendMsg(false);
                        lAreaService.saveLArea(lAreaInfo);
                        mqLAreaList.add(lAreaInfo);
                    }
                }
                //转换为json 格式发送
                rmsLogService.debug(siteId, "发送了区域状态改变通知{}", JsonUtils.toJson(mqLAreaList));

                messagePub.sendString(JsonUtils.toJson(mqLAreaList), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
                return new ResponseEntity(lArea, HttpStatus.OK);
            } else {
                throw new RMSException(ResultCode.FAILED.getCode(), "改变区域配置状态失败，传入的参数code为Null或者status为null");
            }
        } else {
            if (null != lArea.getAreaCode()) {
                lArea.setAreaType(EStopType.Logic);
                lArea.setSendMsg(false);
                lArea.setUpdatedByUser(userName);
                lArea.setCode("Site"+siteId+ "Logic"+lArea.getAreaCode());
                //保存区域操作日志
                lAreaService.saveLAreaLog(siteId, lArea, lArea.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
            } else {
                lArea.setCode("Site"+siteId);
                lArea.setAreaType(EStopType.Site);
                lArea.setSendMsg(false);
                lArea.setUpdatedByUser(userName);
                //保存区域操作日志
                lAreaService.saveLAreaLog(siteId, lArea, lArea.isActivated() ? LogType.ENABLE : LogType.DISABLE, UserThreadLocalManager.getUserName());
            }
            mqLAreaList.add(lArea);
            //转换为json 格式发送
            rmsLogService.debug(siteId, "发送了区域状态改变通知{}", JsonUtils.toJson(mqLAreaList));
            messagePub.sendString(JsonUtils.toJson(mqLAreaList), DaoPubCommonTopic.EMERGENCY_STOP_CHANGE + Util.getMonitorPrefix(siteId));
            return new ResponseEntity(lAreaService.saveLArea(lArea), HttpStatus.OK);
        }
    }

    /**
     * 删除区域配置信息
     *
     * @param lArea 区域编码
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/removeLArea", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity removeLArea(@RequestBody LArea lArea) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(lArea,"lArea");
        if (null != lArea.getCode()) {
            lAreaService.removeLArea(siteId, lArea.getCode());
        }
        if (null != lArea.getGroup() && null != lArea.getMapId()) {
            List<LArea> lAreaList = lAreaService.getLAreas(lArea.getMapId());
            for (LArea lArea1 : lAreaList) {
                if (null != lArea1 && lArea.getGroup().equals(lArea1.getGroup())) {
                    lAreaService.removeLArea(siteId, lArea1.getCode());
                }
            }
        }

        //保存区域操作日志
        lAreaService.saveLAreaLog(siteId, lArea, LogType.REMOVE, UserThreadLocalManager.getUserName());

        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取Site区域操作日志
     *
     * @param pageParamDTO 查询参数
     *
     * @return 区域操作日志
     * @throws Exception
     */
    @RequestMapping(value = "/getLAreaLogs", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResponseDTO<LAreaLog>> getLAreaLogs(@RequestBody LAreaPageParamDTO pageParamDTO) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        PageResponseDTO<LAreaLog> lAreaLogs = lAreaService.getLAreaLogs(siteId, pageParamDTO);
        return new ResponseEntity(lAreaLogs, HttpStatus.OK);
    }
}
