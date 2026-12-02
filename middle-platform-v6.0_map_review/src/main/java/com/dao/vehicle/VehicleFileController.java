package com.dao.vehicle;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleDownLoadFileDTO;
import com.dao.vehicle.dto.VehicleFileDTO;
import com.dao.vehicle.dto.VehicleLogFileStatusDTO;
import com.dao.vehicle.entity.VehicleFileTask;
import com.dao.vehicle.entity.VehicleFileTaskType;
import com.dao.vehicle.service.VehicleFileService;
import com.dao.vehicle.service.VehicleFileTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jiewang
 * @description 小车日志及固件接口
 * @date 2022/6/22
 */
@RestController
@Slf4j
@RequestMapping("/dao/vehicle/file")
public class VehicleFileController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    VehicleFileService vehicleFileService;

    @Autowired
    VehicleFileTaskService vehicleFileTaskService;

    /**
     * 把小车日志下载到服务器
     *
     * @param vehicleFileDTOList
     * @return
     */
    @PostMapping("/downloadLog")
    public ResponseEntity downloadLog(@RequestBody List<VehicleFileDTO> vehicleFileDTOList) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if(!CollectionUtils.isEmpty(vehicleFileDTOList)){
            vehicleFileDTOList.forEach(vehicleFileDTO->{
                String filePath = vehicleFileService.getFileDir(vehicleFileDTO.getVehicleCode(),vehicleFileDTO.getVehicleType(), "0",siteId);
                vehicleFileDTO.setFilePath(filePath);
                vehicleFileService.downloadLog(siteId, vehicleFileDTO);
            });
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    //todo 批量下载

    /**
     * 上传固件到小车
     *
     * @param vehicleFileDTOList
     * @return
     */
    @PostMapping("/uploadFirmwareFile")
    public ResponseEntity uploadFirmware(@RequestBody List<VehicleFileDTO> vehicleFileDTOList) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if(!CollectionUtils.isEmpty(vehicleFileDTOList)){
            vehicleFileDTOList.forEach(vehicleFileDTO->{
                String filePath = vehicleFileService.getFileDir(vehicleFileDTO.getVehicleCode(), vehicleFileDTO.getVehicleType(),"1",siteId);
                vehicleFileDTO.setFilePath(filePath);
                vehicleFileService.uploadFirmware(siteId, vehicleFileDTO);
            });
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 升级固件（发送复位命令）
     *
     * @param vehicleFileDTOList
     * @return
     */
    @PostMapping("/upgradeVehicle")
    public ResponseEntity upgradeVehicle(@RequestBody List<VehicleFileDTO> vehicleFileDTOList) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if(!CollectionUtils.isEmpty(vehicleFileDTOList)){
            vehicleFileDTOList.forEach(vehicleFileDTO->{
                vehicleFileService.upgradeVehicle(siteId, vehicleFileDTO);
            });
        }

        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 上传固件到服务器
     *
     * @param file
     * @return
     */
    @PostMapping("/upload")
    public ResponseEntity upload(@RequestParam("file") MultipartFile file) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if (file.isEmpty()) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.file.notSelectFile");
        }
        String fileName = file.getOriginalFilename();
        String filePath = vehicleFileService.getFileDir(null,null, "1",siteId);
        vehicleFileService.upload(siteId, fileName, filePath, file);
        return new ResponseEntity(HttpStatus.OK);
    }

//    /**
//     * 查询文件任务
//     * @return
//     */
//    @RequestMapping(value = "/getVehicleFileTaskList", method = RequestMethod.POST)
//    public ResponseEntity<VehicleFileTask> getVehicleFileTaskList(VehicleFileTaskSearchParam vehicleFileTaskSearchParam) {
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        vehicleFileTaskSearchParam.setSiteId(siteId);
//        try {
//            return new ResponseEntity(vehicleFileTaskService.getVehicleFileTaskList(vehicleFileTaskSearchParam), HttpStatus.OK);
//        } catch (Exception e) {
//            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
//            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
//        }
//    }

    /**
     * 查询上传固件名
     *
     * @return
     */
    @RequestMapping(value = "/selectUploadFileNameList", method = RequestMethod.GET)
    public ResponseEntity selectUploadFileName() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<String> upLoadFileNames = vehicleFileService.getUploadFileNameList(siteId);
            return new ResponseEntity(upLoadFileNames, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查询上传的固件任务 固件到小车/小车升级任务
     *
     * @return
     */
    @GetMapping("/getFirmwareList")
    public ResponseEntity<VehicleLogFileStatusDTO> getFirmwareList() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try{
            List<VehicleFileTaskType> list = new ArrayList<>();
            list.add(VehicleFileTaskType.UPLOAD);
            list.add(VehicleFileTaskType.UPGRADE);
            List<VehicleLogFileStatusDTO> firmwareList  = vehicleFileService.getFileStatusList(siteId,list,false);
            return new ResponseEntity(firmwareList, HttpStatus.OK);
        }catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查询固件升级历史任务
     *
     * @return
     */
    @GetMapping("/getUpgradeList")
    public ResponseEntity<VehicleFileTask> getUpgradeList(@RequestParam String vehicleCode,@RequestParam String vehicleType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(vehicleCode,"vehicleCode");
        AssertUtils.checkMandatoryFailed(vehicleCode,"vehicleType");
        try{
            List<VehicleFileTask> upgradeList  = vehicleFileService.getFileHistoryList(siteId,vehicleCode,vehicleType);
            return new ResponseEntity(upgradeList, HttpStatus.OK);
        }catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 查询下载的日志任务
     *
     * @return
     */
    @GetMapping("/getLogList")
    public ResponseEntity<VehicleLogFileStatusDTO> getLogList() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try{
            List<VehicleFileTaskType> list = new ArrayList<>();
            list.add(VehicleFileTaskType.DOWNLOAD);
            List<VehicleLogFileStatusDTO> logList  = vehicleFileService.getFileStatusList(siteId,list,true);
            return new ResponseEntity(logList, HttpStatus.OK);
        }catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 下载文件
     * 从服务器下载日志文件？
     * @param 
     * @return
     */
    @GetMapping("/downloadFile")
    public ResponseEntity downloadFile(@RequestParam String vehicleCode,@RequestParam String vehicleType,@RequestParam String fileName) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(vehicleCode,"vehicleCode");
        AssertUtils.checkMandatoryFailed(vehicleType,"vehicleType");
        AssertUtils.checkMandatoryFailed(fileName,"fileName");
        VehicleDownLoadFileDTO downLoadFileDTO = new VehicleDownLoadFileDTO();
        downLoadFileDTO.setFileName(fileName);
        downLoadFileDTO.setVehicleCode(vehicleCode);
        downLoadFileDTO.setVehicleType(vehicleType);
        ResponseEntity responseEntity = vehicleFileService.downloadFile(downLoadFileDTO,siteId);
        return responseEntity;
    }

    /**
     * 删除 上传的固件文件
     */
    @PostMapping("/batchDeleteFile")
    public ResponseEntity batchDeleteFile(@RequestBody List<String> fileNames) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleFileService.batchDeleteFile(fileNames,siteId);
        return new ResponseEntity(HttpStatus.OK);
    }

}
