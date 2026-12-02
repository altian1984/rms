package com.dao.common.error;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.error.ErrorDefinition;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import com.dao.vehicle.entity.VehicleErrorRecordSearchParam;
import com.dao.vehicle.service.VehicleErrorRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 小车故障定义接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/errorDefinition")
public class ErrorDefinitionController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ErrorDefinitionService errorDefinitionService;

    @Autowired
    private VehicleErrorRecordService vehicleErrorRecordService;


    /**
     * 保存Vehicle故障定义
     *
     * @param errorDefinition
     * @return
     */
    @RequestMapping(value = "/saveErrorDefinition", method = RequestMethod.POST)
    public void saveErrorDefinition(@RequestBody ErrorDefinition errorDefinition) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            AssertUtils.checkMandatoryFailed(errorDefinition, "errorDefinition");
            AssertUtils.checkMandatoryFailed(errorDefinition.getAdapterType(), "adapterType");
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            errorDefinitionService.saveErrorDefinition(errorDefinition);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

//    /**
//     * 添加Vehicle故障定义
//     *
//     * @param errorDefinition
//     * @return
//     */
//    @RequestMapping(value = "/addErrorDefinition", method = RequestMethod.POST)
//    public void addErrorDefinition(@RequestBody ErrorDefinition errorDefinition) {
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        try {
//            AssertUtils.checkMandatoryFailed(errorDefinition, "errorDefinition");
//            AssertUtils.checkMandatoryFailed(errorDefinition.getAdapterType(), "adapterType");
//            String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//            errorDefinitionService.addErrorDefinition(errorDefinition);
//        } catch (Exception e) {
//            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
//            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
//        }
//    }
//
//    /**
//     * 修改Vehicle故障定义
//     *
//     * @param errorDefinition
//     * @return
//     */
//    @RequestMapping(value = "/updateErrorDefinition", method = RequestMethod.POST)
//    public void updateErrorDefinition(@RequestBody ErrorDefinition errorDefinition) {
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        try {
//            AssertUtils.checkMandatoryFailed(errorDefinition, "errorDefinition");
//            String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//            AssertUtils.checkMandatoryFailed(errorDefinition.getAdapterType(), "adapterType");
//            errorDefinitionService.updateErrorDefinition(errorDefinition);
//        } catch (Exception e) {
//            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
//            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
//        }
//    }

    /**
     * 批量删除Vehicle故障定义
     *
     * @param
     * @return
     */
    @RequestMapping(value = "/batchDeleteErrorDefinition", method = RequestMethod.POST)
    public void batchDeleteErrorDefinition(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            errorDefinitionService.batchDeleteErrorDefinition(ids);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据id查询Vehicle故障定义
     *
     * @param id
     * @return
     */
    @RequestMapping(value = "/selectErrorDefinitionById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity selectErrorDefinitionById(@RequestParam String id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            ErrorDefinition errorDefinition = errorDefinitionService.selectErrorDefinitionById(id);
            return new ResponseEntity(errorDefinition, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 分页查询Vehicle故障定义
     *
     * @return
     */
    @RequestMapping(value = "/selectErrorDefinitionByPage", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity selectErrorDefinitionByPage(@RequestBody ErrorDefinitionSearchParam errorDefinitionSearchParam) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            AssertUtils.checkMandatoryFailed(errorDefinitionSearchParam.getAdapterType(), "adapterType");
            errorDefinitionSearchParam.setSiteId(siteId);
            return new ResponseEntity(errorDefinitionService.selectErrorDefinitionByPage(errorDefinitionSearchParam), HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(errorDefinitionSearchParam.getSiteId(), e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查询Vehicle故障定义集合
     *
     * @return
     */
    @RequestMapping(value = "/getErrorDefinitionList", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getErrorDefinitionList(@RequestBody ErrorDefinitionSearchParam errorDefinitionSearchParam) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            errorDefinitionSearchParam.setSiteId(siteId);
            return new ResponseEntity(errorDefinitionService.selectErrorDefinitionList(errorDefinitionSearchParam), HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 从json文件将故障定义存到mongodb
     *
     * @param
     * @return
     */
    @RequestMapping(value = "/addErrorDefinitionFormJsonFile", method = RequestMethod.GET)
    public void addErrorDefinitionFormJsonFile() {
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        try {
//            String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//            errorDefinitionService.addErrorDefinitionFormJsonFile(RobotType.LatentLifting, LatentConstant.ERROR_DEFINITION_PATH);
//        } catch (Exception e) {
//            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
//            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
//        }
    }

    /**
     * 将故障定义列表数据导出成json文件
     *
     * @param response
     * @param batchExportErrorDefinitionDTO
     * @return
     */
    @RequestMapping(value = "/batchExportErrorDefinitionJsonFile")
    public void batchExportErrorDefinitionJsonFile(HttpServletResponse response, @RequestBody BatchExportErrorDefinitionDTO batchExportErrorDefinitionDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            errorDefinitionService.batchExportErrorDefinitionJsonFile(response, batchExportErrorDefinitionDTO);
        } catch (Exception e) {
            rmsLogService.apiError(batchExportErrorDefinitionDTO.getSiteId(), e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取小车故障记录
     * @param param
     * @return
     */
    @RequestMapping(value = "/getVehicleErrorRecord", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getVehicleErrorRecord(@RequestBody VehicleErrorRecordSearchParam param) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            param.setSiteId(siteId);
            return new ResponseEntity<>(vehicleErrorRecordService.getVehicleErrorRecordPageData(param), HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(param.getSiteId(), e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 故障信息导出成excel
     * @param httpResponse
     * @param param
     */
    @RequestMapping("/getVehicleErrorRecordExcel")
    public void getVehicleErrorRecordExcel(HttpServletResponse httpResponse, @RequestBody VehicleErrorRecordSearchParam param){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleErrorRecordService.getVehicleErrorRecordExcel(httpResponse, param, siteId);

    }
}
