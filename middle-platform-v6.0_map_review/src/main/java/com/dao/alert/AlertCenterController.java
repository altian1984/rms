package com.dao.alert;

import com.dao.alert.entity.*;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.util.AssertUtils;
import com.dao.vehicle.dto.VehicleInfoDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author qianl
 * @description: 告警中心
 * @date 2021-12-20
 */
@RestController
@Slf4j
@RequestMapping("/dao/alertCenter")
public class AlertCenterController {

    private RMSLogService rmsLogService;

    @Autowired
    private void inLogService(RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }
    @Autowired
    private AlertCenterService alertCenterService;


    /**
     * 保存广播频道 配置
     *
     * @return
     */
    @RequestMapping(value = "/saveBroadCastChannel", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BroadCastChannel> saveBroadCastChannel(@RequestBody BroadCastChannel broadCastChannel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        broadCastChannel.setSiteId(siteId);
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            BroadCastChannel result = alertCenterService.saveOrUpdateBroadCastChannel(broadCastChannel);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 查看广播频道 配置
     *
     * @return
     */
    @RequestMapping(value = "/getBroadCastChannel", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BroadCastChannel> getBroadCastChannel() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<BroadCastChannel> result = alertCenterService.getBroadCastChannel(siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除广播频道 配置
     *
     * @return
     */
    @RequestMapping(value = "/deleteBroadCastChannel", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteBroadCastChannel(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<BroadCastSubscription> list = alertCenterService.getChannelSubscriptionByChannelIds(ids);
            if(CollectionUtils.isEmpty(list)){
                alertCenterService.deleteBroadCastChannel(ids);
                return new ResponseEntity(ids, HttpStatus.OK);
            }else{
                throw new RMSException(ResultCode.FAILED.getCode(), "广播频道存在用户订阅无法删除！");
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }



    /**
     * 保存广播频道关联用户信息 配置
     *
     * @return
     */
    @RequestMapping(value = "/saveChannelSubscription", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveChannelSubscription(@RequestBody BroadCastSubscriptionDTO broadCastSubscriptionDTO ) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            alertCenterService.saveChannelSubscription(broadCastSubscriptionDTO);
            return new ResponseEntity(broadCastSubscriptionDTO, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查看广播频道关联用户信息 配置
     *
     * @return
     */
    @RequestMapping(value = "/getChannelSubscription", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BroadCastSubscription> getChannelSubscription(@RequestParam String userId ) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<BroadCastSubscription> result = alertCenterService.getChannelSubscriptionBYUserId(userId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除广播频道关联用户 配置
     *
     * @return
     */
    @RequestMapping(value = "/deleteChannelSubscription", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteChannelSubscription(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            alertCenterService.deleteChannelSubscription(ids);
            return new ResponseEntity(ids, HttpStatus.OK);
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }




    /**
     * 获取数据库告警中心 分页
     *
     * @return
     */
    @RequestMapping(value = "/getAlertCenter", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AlertCenter> getAlertCenter(AlertCenterSearchParam alertCenterSearchParam) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        alertCenterSearchParam.setSiteId(siteId);
        try {
            PageResponseData<AlertCenter> result = alertCenterService.getDBAlertCenters(alertCenterSearchParam);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据小车id或者任务id获取告警信息
     *
     * @return
     */
    @RequestMapping(value = "/getAlertCentersByTaskIdOrVehicleCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AlertCenter> getAlertCentersByTaskIdOrVehicleCode(@RequestParam(required = false) String taskId, @RequestParam(required = false) String vehicleCode,@RequestParam(required = false) String vehicleModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<AlertCenter> alertCenterList=alertCenterService.getAlertCentersBYTaskIdOrVehicleCode(siteId,taskId,vehicleCode,vehicleModel);
            return new ResponseEntity(alertCenterList, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据id获取告警信息
     * @param
     * @return
     */
    @RequestMapping(value = "/getAlertCenterById/{alertCenterId}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAlertCenterById(@PathVariable("alertCenterId") String alertCenterId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            AlertCenter alertCenter = alertCenterService.getAlertCenterById(alertCenterId);
            return new ResponseEntity(alertCenter, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 获取未解除告警总数
     *
     * @return
     */
    @RequestMapping(value = "/getAlertCenterCount", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAlertCenterCount(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Integer count = alertCenterService.getAlertCenterCount(siteId);
        return new ResponseEntity(count, HttpStatus.OK);
    }

    /**
     * 获取未解除告警总数
     *
     * @return
     */
    @RequestMapping(value = "/getErrorAlertCenterCount", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getErrorAlertCenterCount(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Integer count = alertCenterService.getErrorAlertCenterCount(siteId);
        return new ResponseEntity(count, HttpStatus.OK);
    }
    /**
     * 批量完成处理
     * @return
     */
    @RequestMapping(value = "/batchUpdateAlertCenter", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchUpdateAlertCenter(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            alertCenterService.batchUpdateAlertCenter(ids,siteId);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 批量处理小车告警
     * @return
     */
    @RequestMapping(value = "/batchHandleVehicleAlertCenter", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchHandleVehicleAlertCenter(@RequestBody List<VehicleInfoDTO> vehicleInfoDTOS) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            alertCenterService.batchHandleVehicleAlertCenter(vehicleInfoDTOS,siteId);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 全部完成处理
     *
     * @return
     */
    @RequestMapping(value = "/updateAllAlertCenter", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void updateAllAlertCenter() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            alertCenterService.updateAllAlertCenter(siteId);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取小车类型告警 不分页
     *
     * @return
     */
    @RequestMapping(value = "/getAlertCentersByType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AlertCenter> getAlertCentersByType() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<AlertCenter> result = alertCenterService.getAlertCentersByType(AlertType.VEHICLE_ALERT,siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

}
