package com.dao.charger.controller;

import com.dao.charger.entity.ChargeErrorRecordSearchParam;
import com.dao.charger.service.ChargerErrorRecordService;
import com.dao.common.PageResponseData;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.entity.charger.ChargerErrorRecord;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 充电桩故障接口
 */
@Slf4j
@RestController
@RequestMapping("/dao/chargeErrorRecord")
public class ChargeErrorRecordController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ChargerErrorRecordService chargerErrorRecordService;

    /**
     * 查询充电桩上报的错误
     * @param chargeErrorRecordSearchParam
     * @return
     */
    @RequestMapping(value = "/getChargerErrorRecord", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResponseData<ChargerErrorRecord>> getChargerErrorRecord(@RequestBody ChargeErrorRecordSearchParam chargeErrorRecordSearchParam){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        chargeErrorRecordSearchParam.setSiteId(siteId);
        PageResponseData<ChargerErrorRecord> chargerErrorRecord = chargerErrorRecordService.getChargerErrorRecord(chargeErrorRecordSearchParam);
        return new ResponseEntity<>(chargerErrorRecord, HttpStatus.OK);
    }

    /**
     * 获取充电桩故障编码国际化
     * @return
     */
    @RequestMapping(value = "/getChargerErrorCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String,String>> getChargeErrorCode(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String,String> chargeErrorCode = chargerErrorRecordService.getChargeErrorCode();
        return new ResponseEntity(chargeErrorCode, HttpStatus.OK);
    }

    
}
