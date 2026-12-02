package com.dao.charger.controller;

import com.dao.charger.dto.ChargeStrategyDTO;
import com.dao.charger.dto.ChargeStrategyIdleDTO;
import com.dao.charger.dto.ChargerUpdateDTO;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.entity.ChargingStrategyValue;
import com.dao.charger.entity.IdleHoursStrategy;
import com.dao.charger.service.ChargerService;
import com.dao.charger.vo.ChargerVO;
import com.dao.charger.service.ChargingStrategyService;
import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.charger.ChargerAdapterLoginDTO;
import com.dao.dto.adapter.charger.ChargerDiscoveryDTO;
import com.dao.dto.base.ResultDTO;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 充电桩
 *
 * @author wallen
 * @date 20220510
 */
@Slf4j
@RestController
@RequestMapping("/dao")
public class ChargerController {


    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ChargerService chargerService;

    @Autowired
    private ChargingStrategyService chargingStrategyService;

    @Autowired
    private IdleHoursStrategyService idleHoursStrategyService;
    /**
     * 查询充电桩列表
     *
     * @param adapterType 适配器类型
     * @param filterType  过滤类型：ALL(全部),UNREGISTER(未注册),REGISTERED(已注册)
     * @return
     */
    @GetMapping("/chargers")
    public ResponseEntity<List<ChargerVO>> getChargerList(@RequestParam(required = false) String adapterType,
                                                        @RequestParam(required = false) String filterType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<ChargerVO> chargerList = chargerService.getChargerList(siteId, adapterType, filterType);
            return new ResponseEntity<>(chargerList, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    /**
     * 根据地图充电桩code查询充电桩
     *
     * @param mapChargerCode
     * @return
     */
    @GetMapping("/charger/{mapChargerCode}")
    public ResponseEntity<ChargerVO> getCharger(@PathVariable String mapChargerCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            ChargerVO charger = chargerService.getCharger(siteId, mapChargerCode);
            return new ResponseEntity<>(charger, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    /**
     * 充电桩批量修改（注册/注销/启用/禁用/清除故障/解除占用）
     *
     * @param chargerUpdateDTO
     * @return
     */
    @PutMapping("/chargers")
    public ResponseEntity<ResultDTO> updateCharger(@RequestBody ChargerUpdateDTO chargerUpdateDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(chargerUpdateDTO, "chargerUpdateDTO");
        AssertUtils.checkMandatoryFailed(chargerUpdateDTO.getUpdateType(), "updateType");
        AssertUtils.checkMandatoryFailed(chargerUpdateDTO.getIds(), "ids");
        try {
            return chargerService.updateCharger(siteId, chargerUpdateDTO);
        } catch (Exception e) {
            rmsLogService.error(siteId, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    /**
     * 充电桩适配器类型列表
     *
     * @return
     */
    @GetMapping("/charger/adapterTypes")
    public ResponseEntity<List<ChargerAdapterLoginDTO>> getChargerAdapterTypeList() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<ChargerAdapterLoginDTO> chargerAdapterLogins = chargerService.getChargerAdapterTypeList();
            return new ResponseEntity<>(chargerAdapterLogins,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    /**
     * 添加发现
     *
     * @param chargerDiscovery
     * @return
     */
    @PutMapping("/charger/addDiscovery")
    public ResponseEntity<ResultDTO> addDiscovery(@RequestBody ChargerDiscoveryDTO chargerDiscovery){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            ResultDTO resultDTO = chargerService.addDiscovery(chargerDiscovery);
            return new ResponseEntity<>(resultDTO,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    /**
     * 地图充电桩列表接口
     *
     * @return
     */
    @GetMapping("/charger/getMapChargers")
    public ResponseEntity<List<MapCharger>> getMapChargerList(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<MapCharger> chargerMaps = chargerService.getMapChargerList(siteId);
            return new ResponseEntity<>(chargerMaps, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    /**
     * 获取当前充电策略
     *
     * @param Id
     * @return
     */
    @RequestMapping(value = "/getCurrentChargerType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChargingStrategyType> getCurrentChargerType(@RequestParam String Id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            ChargingStrategyType ChargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, Id);
            return new ResponseEntity(ChargingStrategyType, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取充电参数的默认值
     * @return
     */
    @RequestMapping(value = "/getDefaultChargingStrategy", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ChargingStrategy getChargingStrategy() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        ChargingStrategy chargingStrategy = new ChargingStrategy();
        String id = Util.createId(siteId, "GLOBAL");
        chargingStrategy.setId(id);
        chargingStrategy.setDesc("DEFAULT");
        chargingStrategy.setName("DEFAULT");
        chargingStrategy.setCode("GLOBAL");
        Map<ChargingStrategyType, ChargingStrategyValue> strategyValue = new HashMap<>();
        strategyValue.put(ChargingStrategyType.Normal, new ChargingStrategyValue());
        ChargingStrategyValue idleChargingStrategyValue = new ChargingStrategyValue();
        idleChargingStrategyValue.setVehicleChargingBatteryMinValue(70);
        idleChargingStrategyValue.setVehicleChargingVoltageMinValue(46.5f);
        idleChargingStrategyValue.setVehicleChargingBatteryMaxValue(85);
        idleChargingStrategyValue.setVehicleChargingVoltageMaxValue(53.5f);
        idleChargingStrategyValue.setVehicleChargingBatteryRunnableValue(50);
        strategyValue.put(ChargingStrategyType.IdleHours, idleChargingStrategyValue);
        chargingStrategy.setStrategyValue(strategyValue);
        return chargingStrategy;
    }

    /**
     * 获取所有的充电参数
     * @return
     */
    @RequestMapping(value = "/getAllChargingStrategy", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ChargeStrategyDTO>> getAllChargingStrategy(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<ChargeStrategyDTO> allChargingStrategy = chargingStrategyService.getAllChargingStrategy(siteId);
        return new ResponseEntity<>(allChargingStrategy, HttpStatus.OK);
    }

    /**
     * 根据充电策略Id获取充电策略
     * @return
     */
    @RequestMapping(value = "/getChargingStrategyById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChargeStrategyIdleDTO> getChargingStrategyById(@RequestParam String Id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        ChargeStrategyIdleDTO chargingStrategyAndIdleById = chargingStrategyService.getChargingStrategyAndIdleById(Id, siteId);
        return new ResponseEntity<>(chargingStrategyAndIdleById, HttpStatus.OK);
    }

    /**
     * 保存充电策略
     * @param chargingStrategy
     */
    @RequestMapping(value = "/saveChargeStrategy", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChargeStrategyIdleDTO> saveChargeStrategy(@RequestBody ChargeStrategyIdleDTO chargingStrategy){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        ChargeStrategyIdleDTO chargeStrategyIdleDTO = chargingStrategyService.saveChargeStrategy(siteId, chargingStrategy);
        return new ResponseEntity(chargeStrategyIdleDTO, HttpStatus.OK);
    }

    /**
     * 保存闲时策略
     * @param idleHoursStrategy
     */
//    @RequestMapping(value = "/saveIdleHoursStrategy", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity<IdleHoursStrategy> saveIdleHoursStrategy(@RequestBody IdleHoursStrategy idleHoursStrategy){
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        idleHoursStrategy.setSiteId(siteId);
//        IdleHoursStrategy saveResult = idleHoursStrategyService.saveIdleHoursStrategy(siteId,idleHoursStrategy);
//        return new ResponseEntity<>(saveResult, HttpStatus.OK);
//    }

    /**
     * 根据策略Id删除充电策略
     * @param ids
     */
    @RequestMapping(value = "/deleteChargeStrategy", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void deleteChargeStrategy(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        chargingStrategyService.deleteChargeStrategy(siteId, ids);
    }

    /**
     * 根据闲时策略Id查询闲时策略
     * @param Id
     * @return
     */
    @RequestMapping(value = "/getIdleHoursStrategyById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<IdleHoursStrategy> getIdleHoursStrategyById(@RequestParam String Id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        IdleHoursStrategy idleHoursStrategyById = idleHoursStrategyService.getIdleHoursStrategyById(siteId, Id);
        return new ResponseEntity<>(idleHoursStrategyById, HttpStatus.OK);
    }

    /**
     * 根据策略Id获取当前是什么策略
     * @param strategyId
     * @return
     */
    @RequestMapping(value = "/getChargingStrategyTypeByStrategyId", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChargingStrategyType> getChargingStrategyTypeByStrategyId(@RequestParam String strategyId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, strategyId);
        return new ResponseEntity<>(chargingStrategyType, HttpStatus.OK);
    }

}
