package com.dao.device;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.device.DeviceAdapterModel;
import com.dao.entity.device.DeviceCategory;
import com.dao.entity.device.DeviceConnectionParam;
import com.dao.entity.device.action.DeviceAction;
import com.dao.device.adapter.AbstractDeviceAdapter;
import com.dao.device.dto.*;
import com.dao.entity.device.DeviceEntity;
import com.dao.entity.device.connect.PLCConnectionInfo;
import com.dao.entity.device.connect.PLCGroupType;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 设备相关接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/device")
public class DeviceController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private DeviceService deviceService;

    /**
     * 发现plc
     */
    @RequestMapping(value = "/addPLCToScanList", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity addPLCToScanList(@RequestBody PlcScanInfo plcScanInfo) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.addPLCToScanList(plcScanInfo);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 修改plc
     */
    @RequestMapping(value = "/updatePLC", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity updatePLC(@RequestBody PLCConnectionInfo plcConnectionInfo) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        plcConnectionInfo.setSiteId(siteId);
        try {
            deviceService.updatePLC(plcConnectionInfo);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 注册plc
     */
    @RequestMapping(value = "/savePLC", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity savePLC(@RequestBody PlcScanInfo plcScanInfo) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        plcScanInfo.setSiteId(siteId);
        try {
//            deviceService.savePLC(plcConnectionInfo);
            deviceService.addPLCToScanList(plcScanInfo);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 注册plcs
     */
    @RequestMapping(value = "/savePLCs", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity savePLCs(@RequestBody List<PLCConnectionInfo> plcConnectionInfo) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.savePLCs(plcConnectionInfo, siteId);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 注销plc
     */
    @RequestMapping(value = "/unRegisterPLC", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity unRegisterPLC(@RequestBody List<String> plcIds) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.unRegisterPLC(plcIds);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 获取单个id的plc及地址数据
     */
    @GetMapping("/getSinglePLCInfo")
    public ResponseEntity getSinglePLCInfo(@RequestParam String plcId, @RequestParam Integer address) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            Short result = deviceService.getSinglePLCInfo(plcId, address);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有的plc信息
     */
    @GetMapping("/getAllPLCInfo")
    public ResponseEntity getAllPLCInfo(@RequestParam Boolean withAddressValue) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<PLCConnectionInfo> result = deviceService.getAllPLCInfo(siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有的plc信息
     */
    @GetMapping("/getPLCInfoById")
    public ResponseEntity getPLCInfoById(@RequestParam String id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            PLCConnectionInfo result = deviceService.getPLCInfoByPlcId(id);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 修改plc地址的值
     */
    @RequestMapping(value = "/updatePLCAddressValue", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity updatePLCAddressValue(@RequestBody PLCAddressUpdateDTO plcAddressUpdateDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(plcAddressUpdateDTO.getAddress(), "address");
        try {
            deviceService.updatePLCAddressValue(plcAddressUpdateDTO);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存设备
     */
    @RequestMapping(value = "/saveDevice", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveDevice(@RequestBody DeviceEntity deviceEntity) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        deviceEntity.setSiteId(siteId);
        try {
            deviceService.saveDevice(deviceEntity);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存设备
     */
    @RequestMapping(value = "/getDeviceByDeviceType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getDeviceByDeviceType(@RequestParam String deviceType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<DeviceEntity> result = deviceService.getDeviceByDeviceType(deviceType);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除设备
     */
    @RequestMapping(value = "/deleteDevice", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteDevice(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.deleteDevice(ids, siteId);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存设备类型
     */
    @RequestMapping(value = "/saveDeviceType", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveDeviceType(@RequestBody DeviceCategory deviceType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        deviceType.setSiteId(siteId);
        try {
            deviceService.saveDeviceType(deviceType, siteId);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除设备类型
     */
    @RequestMapping(value = "/deleteDeviceType", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteDeviceType(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.deleteDeviceType(ids, siteId);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有设备类型
     */
    @RequestMapping(value = "/getAllDeviceTypes", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllDeviceTypes() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<DeviceCategory> result = deviceService.getAllDeviceTypes(siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

//    /**
//     * 保存设备动作
//     */
//    @RequestMapping(value = "/saveDeviceActions", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity saveDeviceActions(@RequestBody List<DeviceAction> deviceActionList) {
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        try {
//            deviceService.saveDeviceActions(deviceActionList, siteId);
//            return new ResponseEntity(HttpStatus.OK);
//        } catch (Exception e) {
//            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
//            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
//        }
//    }

    /**
     * 保存设备动作
     */
    @RequestMapping(value = "/saveDeviceActions", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveDeviceActions(@RequestBody List<DeviceAction> deviceActionList) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.saveDeviceActions(deviceActionList, siteId);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据设备id查询设备动作
     */
    @RequestMapping(value = "/getDeviceActionByDeviceId", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getDeviceActionByDeviceId(@RequestParam String deviceId) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<DeviceAction> result = deviceService.getDeviceActionByDeviceId(deviceId, siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据设备id查批量询设备动作
     *
     * @return
     */
    @RequestMapping(value = "/getDeviceActionByDeviceIds", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getDeviceActionByDeviceIds(@RequestBody List<String> deviceIds) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            Map<String, List<DeviceAction>> result = deviceService.getDeviceActionByDeviceIds(deviceIds, siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 绑定设备关联关系
     *
     * @param deviceBindDTO
     * @return
     */
    @RequestMapping(value = "/addOrUpdateBinding", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity addOrUpdateBinding(@RequestBody DeviceBindDTO deviceBindDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(deviceBindDTO.getDeviceCode(), "deviceCode");
        deviceBindDTO.setSiteId(siteId);
        try {
            deviceService.addOrUpdateBinding(deviceBindDTO);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取设备关联关系
     *
     * @return
     */
    @RequestMapping(value = "/getDeviceBinding", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getDeviceBinding() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<DeviceBindDTO> result = deviceService.getDeviceBinding(siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 取消设备绑定
     */
    @RequestMapping(value = "/removeBindingsByDeviceId", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity removeBindingsByDeviceId(@RequestBody List<String> deviceCodes) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.removeBindingsByDeviceId(deviceCodes, siteId);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查找所有设备
     */
    @RequestMapping(value = "/findAllDevices", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DeviceEntity> findAllDevices() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<DeviceEntity> result = deviceService.findAllDevices(siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 根据地图中的 电梯code 获取绑定的设备信息
     */
    @RequestMapping(value = "/getDeviceInfo", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ElevatorInfoDTO> getDeviceInfo(@RequestParam String locationCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            ElevatorInfoDTO result = deviceService.getElevatorInfo(locationCode);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 执行modbus操作接口
     */
    @RequestMapping(value = "/executeModbusCommand", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity executeModbusCommand(@RequestBody ModbusExecuteDTO executeDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(executeDTO.getConnectionType(), "connectionType");
        AssertUtils.checkMandatoryFailed(executeDTO.getType(), "type");
        try {
            Object result = deviceService.executeModbusCommand(executeDTO);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 获取所有的plc信息 根据设备或plc分组
     */
    @GetMapping("/getPLCAddressInfo")
    public ResponseEntity getPLCAddressInfo(@RequestParam Boolean withAddressValue, @RequestParam PLCGroupType type, @RequestParam(required = false) String plcId, @RequestParam(required = false) String deviceId) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<PLCAddressInfoDTO> result = deviceService.getPLCAddressInfo(withAddressValue, type, plcId, deviceId, siteId);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 添加单个plc地址
     */
    @PostMapping("/addPLCAddress")
    public ResponseEntity addPLCAddress(@RequestBody List<PLCAddressDTO> addressDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(addressDTO, "addressDTO");
        try {
            deviceService.addPLCAddress(addressDTO);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除单个plc地址
     */
    @PostMapping("/deletePLCAddress")
    public ResponseEntity deletePLCAddress(@RequestBody List<PLCAddressUpdateDTO> list) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            deviceService.deletePLCAddress(list);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查询所有设备适配器
     */
    @GetMapping("/findAllDeviceAdapter")
    public ResponseEntity findAllDeviceAdapter() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<AbstractDeviceAdapter> result = deviceService.findAllAdapter();
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查询所有设备适配器模型
     */
    @GetMapping("/getAllDeviceAdapterModel")
    public ResponseEntity getAllDeviceAdapterModel() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<DeviceAdapterModel> result = deviceService.getAllDeviceAdapterModel();
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查询所有设备适配器模型 参数
     */
    @GetMapping("/getConnectParams")
    public ResponseEntity getConnectParams() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            Map<String,List<DeviceConnectionParam>> result = deviceService.getConnectParams();
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

}
