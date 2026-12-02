package com.dao.vehicle.service;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sfe4j.service.FileExplorerService;
import com.dao.sfe4j.vo.FileContentVO;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.adapter.AdapterFileHandlerInter;
import com.dao.vehicle.dto.*;
import com.dao.vehicle.entity.VehicleFileTask;
import com.dao.vehicle.entity.VehicleFileTaskType;
import com.dao.vehicle.repository.VehicleFileTaskRepository;
import com.dao.vehicle.repository.VehicleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author jiewang
 * @description
 * @date 2022/6/22
 */
@Component
@Slf4j
public class VehicleFileService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VehicleFileTaskService vehicleFileTaskService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private FileExplorerService fileExplorerService;

    @Autowired
    private VehicleFileTaskRepository vehicleFileTaskRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private VehicleService vehicleService;

    private AdapterFileHandlerInter findByAdapterType(String adapterType) {
        if (adapterType == null) {
            return null;
        }
        return (AdapterFileHandlerInter) SpringUtil.getBean(Constant.ADAPTER_FILE_HANDLER + adapterType);
    }

    /**
     * 下载日志到服务器本地
     *
     * @param vehicleFileDTO
     */
    public void downloadLog(Integer siteId, VehicleFileDTO vehicleFileDTO) {
        String adapterType = vehicleFileDTO.getAdapterType();
        String vehicleCode = vehicleFileDTO.getVehicleCode();
        AdapterFileHandlerInter adapterFileHandler = findByAdapterType(adapterType);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleFileDTO.getVehicleModel());
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleFileDTO.getVehicleModel());
        rmsLogService.info(siteId, "下载类型为[{}]的Vehicle[{}]日志[{}]到服务器。", adapterType, vehicleFileDTO.getVehicleCode(), vehicleFileDTO.getFileName());
        if (null != adapterFileHandler) {

            VehicleFileTask executingTask = vehicleFileTaskService.getExecutingTask(siteId, vehicleFileDTO.getVehicleCode(), "1");
            checkTask(executingTask, vehicleCode, VehicleFileTaskType.DOWNLOAD,vehicleWorkStatusDTO, vehicle.getMaintain());
            VehicleFileTask newFileTask = getNewFileTask(siteId, vehicleCode, VehicleFileTaskType.DOWNLOAD, null, "1", null, vehicleFileDTO.getFileName(), vehicle.getVehicleType(), vehicle.getVehicleModel());
            String format = DateUtil.format(LocalDateTime.now(), DateUtil.NORMAL_DATE_TIME_PATTERN);
            LocalDateTime createTime = DateUtil.parseLocalDateTime(format, DateUtil.NORMAL_DATE_TIME_PATTERN);
            newFileTask.setCreateTime(createTime);
            VehicleFileTask vehicleFileTask = vehicleFileTaskService.saveVehicleFileTask(newFileTask);
            vehicleFileDTO.setVehicleFileTaskId(vehicleFileTask.getFileTaskId());

            adapterFileHandler.downloadLog(siteId, vehicleFileDTO);
        }
    }

    /**
     * 上传固件到小车
     *
     * @param vehicleFileDTO
     */
    public void uploadFirmware(Integer siteId, VehicleFileDTO vehicleFileDTO) {
        String adapterType = vehicleFileDTO.getAdapterType();
        String vehicleCode = vehicleFileDTO.getVehicleCode();
        AdapterFileHandlerInter adapterFileHandler = findByAdapterType(adapterType);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleFileDTO.getVehicleModel());
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleFileDTO.getVehicleModel());
        rmsLogService.info(siteId, "上传类型为[{}]的固件[{}]到Vehicle[{}]。", adapterType, vehicleFileDTO.getVehicleCode());
        if (null != adapterFileHandler) {

            VehicleFileTask executingTask = vehicleFileTaskService.getExecutingTask(siteId, vehicleFileDTO.getVehicleCode(), "1");
            checkTask(executingTask, vehicleCode, VehicleFileTaskType.UPLOAD,vehicleWorkStatusDTO, vehicle.getMaintain());
            VehicleFileTask newFileTask = getNewFileTask(siteId, vehicleCode, VehicleFileTaskType.UPLOAD, vehicleFileDTO.getFileName(), "1", null,null, vehicle.getVehicleType(), vehicle.getVehicleModel());
            VehicleFileTask vehicleFileTask = vehicleFileTaskService.saveVehicleFileTask(newFileTask);
            vehicleFileDTO.setVehicleFileTaskId(vehicleFileTask.getFileTaskId());
            adapterFileHandler.uploadFirmware(siteId, vehicleFileDTO);
        }
    }

    /**
     * 升级小车
     *
     * @param vehicleFileDTO
     */
    public void upgradeVehicle(Integer siteId, VehicleFileDTO vehicleFileDTO) {
        String adapterType = vehicleFileDTO.getAdapterType();
        String vehicleCode = vehicleFileDTO.getVehicleCode();
        AdapterFileHandlerInter adapterFileHandler = findByAdapterType(adapterType);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleFileDTO.getVehicleModel());
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleFileDTO.getVehicleModel());
        rmsLogService.info(siteId, "升级类型为[{}]的Vehicle[{}]。", adapterType, vehicleFileDTO.getVehicleCode());

        if (null != adapterFileHandler) {
            VehicleFileTask executingTask = vehicleFileTaskService.getExecutingTask(siteId, vehicleFileDTO.getVehicleCode(), "1");
            checkTask(executingTask, vehicleCode, VehicleFileTaskType.UPGRADE,vehicleWorkStatusDTO, vehicle.getMaintain());
            VehicleFileTask newFileTask = getNewFileTask(siteId, vehicleCode, VehicleFileTaskType.UPGRADE, vehicleFileDTO.getFileName(), "1", null, null, vehicle.getVehicleType(), vehicle.getVehicleModel());
            VehicleFileTask vehicleFileTask = vehicleFileTaskService.saveVehicleFileTask(newFileTask);
            vehicleFileDTO.setVehicleFileTaskId(vehicleFileTask.getFileTaskId());
            adapterFileHandler.upgradeVehicle(siteId, vehicleFileDTO);
        }
    }

    /**
     * 上传固件到服务器
     *
     * @param siteId
     * @param fileName
     * @param filePath
     * @param file
     */
    public void upload(Integer siteId, String fileName, String filePath, MultipartFile file) {
        String fullFilePath = filePath + File.separator + fileName;
        File destination = new File(fullFilePath);
        try {
            file.transferTo(destination);
            rmsLogService.info(siteId, "下载固件[{}]到服务器[{}]目录。", fileName, filePath);
        } catch (IOException e) {
            rmsLogService.error(siteId, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    public List<String> getFirmwareList(VehicleFileDTO vehicleFileDTO) {
        String filePath = vehicleFileDTO.getFilePath();
        return getFileList(filePath);
    }

    public List<String> getFileList(String filePath) {
        List<String> fileList = new ArrayList<>();
        File dir = new File(filePath);
        File[] files = dir.listFiles(); // 该文件目录下文件全部放入数组
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                if (!files[i].isDirectory()) { // 如果不是文件夹
//                  String strFileName = files[i].getAbsolutePath();
                    String strFileName = files[i].getName();
                    fileList.add(strFileName);
                }
            }

        }
        return fileList;
    }

    public List<String> getLogList(VehicleFileDTO vehicleFileDTO) {
        String filePath = vehicleFileDTO.getFilePath();
        return getFileList(filePath);
    }

    /**
     * 查询所有小车当前最新的文件状态
     *
     * @param siteId
     * @return
     */
    public List<VehicleLogFileStatusDTO> getFileStatusList(Integer siteId,List<VehicleFileTaskType> list,boolean flag) {
        List<VehicleLogFileStatusDTO> vehicleFileStatusDTOList = new ArrayList<>();
        List<Vehicle> vehicles = vehicleRepository.findBySiteId(siteId);
        if (!CollectionUtils.isEmpty(vehicles)) {
            String userLanguage = UserThreadLocalManager.getUserLanguage();
            for (Vehicle vehicle : vehicles) {
                VehicleLogFileStatusDTO vehicleFileStatusDTO = new VehicleLogFileStatusDTO();
                VehicleFileTask fileTask = vehicleFileTaskService.getLatestVehicleFileTask(siteId, vehicle.getVehicleCode(),vehicle.getVehicleType(), list);
                if (fileTask != null) {
                    vehicleFileStatusDTO.setFileStatus(fileTask.getFileStatus());
                    vehicleFileStatusDTO.setVehicleFileTaskType(fileTask.getVehicleFileTaskType());
                    vehicleFileStatusDTO.setFileProgress(fileTask.getFileProgress());
                    vehicleFileStatusDTO.setFileTaskId(fileTask.getFileTaskId());
                    if(flag){
                        vehicleFileStatusDTO.setFileName(fileTask.getDownLoadLogName());
                    }else{
                        vehicleFileStatusDTO.setFileName(fileTask.getFirmwareName());
                    }
                }
                vehicleFileStatusDTO.setVehicleCode(vehicle.getVehicleCode());
                vehicleFileStatusDTO.setVehicleType(vehicle.getVehicleType());
                vehicleFileStatusDTO.setVehicleModel(vehicle.getVehicleModel());
                if (vehicle.getVehicleType() != null){
                    String translate = vehicleService.getVehicleTypeTranslate(vehicle.getSiteId(), vehicle.getVehicleType());
                    vehicleFileStatusDTO.setVehicleTypeName(translate);
                }
                vehicleFileStatusDTOList.add(vehicleFileStatusDTO);
            }
        }
        return vehicleFileStatusDTOList;
    }

    /**
     * 查询所有小车文件历史状态
     *
     * @param siteId
     * @return
     */
    public List<VehicleFileTask> getFileHistoryList(Integer siteId,String vehicleCode,String vehicleType) {
        return vehicleFileTaskRepository.findAllBySiteIdAndVehicleCodeAndVehicleTypeAndVehicleFileTaskTypeOrderByUpdateTimeDesc(siteId,vehicleCode,vehicleType,VehicleFileTaskType.UPLOAD);
    }

    /**
     * 下载文件到本地
     * @return
     */
    public ResponseEntity downloadFile(VehicleDownLoadFileDTO vehicleDownLoadFileDTO,Integer siteId)  {

        String filePath = getFileDir(vehicleDownLoadFileDTO.getVehicleCode(), vehicleDownLoadFileDTO.getVehicleType(),"0",siteId);
        File file = new File(filePath);
        File[] files = file.listFiles();
        String fileName = null;
        if(files!=null){
            List<File> fileList = Arrays.asList(files);
            //筛选符合名称的 日志并按时间倒序排列
            fileList= fileList.stream().filter(item->item.getName().contains(vehicleDownLoadFileDTO.getFileName()))
                    .sorted(Comparator.comparing(File::lastModified).reversed()).collect(Collectors.toList());
//            for (File f : files) {
//                if(f.getName().contains(vehicleDownLoadFileDTO.getFileName())){
//                    fileName = f.getName();
//                    break;
//                }
//            }
            if(!CollectionUtils.isEmpty(fileList)){
                fileName = fileList.get(0).getName();
            }
        }
        filePath = filePath + File.separator + fileName;
        FileContentVO fileContentVO = fileExplorerService.readFile(filePath);
        if(fileContentVO!=null){
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.set("Access-Control-Expose-Headers","Content-disposition");
                headers.set("Content-disposition","attachment; filename=" + URLEncoder.encode( fileContentVO.getFileName(), "UTF-8"));
                return ResponseEntity
                        .status(200)
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .contentLength(fileContentVO.getContent().length)
                        .headers(headers)
                        .body(fileContentVO.getContent());
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
                return null;//TODO return server error
            }
        }else{
            throw new RMSException(ResultCode.FAILED.getCode(),MessageConstant.PLATFORM_RMSEXCEPTION_VEHICLE_LOG_DOWNLOAD);
        }
    }

    /**
     * 批量删除下载的固件
     * @param fileNames
     * @return
     */
    public void batchDeleteFile(List<String> fileNames,Integer siteId) {
        String filePath = getFileDir(null, null,"1",siteId);
        if (!CollectionUtils.isEmpty(fileNames)){
            File targetFile = new File(filePath);
            File[] files = targetFile.listFiles();
            for (File file : files) {
                if(fileNames.contains(file.getName())){
                    file.delete();
                }
            }
        }
    }


    public void checkTask(VehicleFileTask fileTask, String vehicleCode, VehicleFileTaskType fileTaskType, VehicleWorkStatusDTO vehicleWorkStatusDTO,Boolean disabled){
        if (null != fileTask){
            if (fileTask.getVehicleFileTaskType().equals(VehicleFileTaskType.DOWNLOAD)){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvInDownload" , vehicleCode);
            }else if (fileTask.getVehicleFileTaskType().equals(VehicleFileTaskType.UPGRADE)){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvInUpGrade" , vehicleCode);
            }else if (fileTask.getVehicleFileTaskType().equals(VehicleFileTaskType.UPLOAD)){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvInUpLoad", vehicleCode);
            }
        }
        if (vehicleWorkStatusDTO.getVehicleStatus() == null || OnlineStatus.OFFLINE.equals(vehicleWorkStatusDTO.getOnlineStatus())){
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvNotExistOrOffline" , vehicleCode);
        }else if (disabled != null && !disabled){
//            if (VehicleFileTaskType.UPGRADE.equals(fileTaskType)){
//                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvNotInMaintain" , vehicleCode);
//            }else if (VehicleFileTaskType.UPLOAD.equals(fileTaskType)){
//                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvNotInMaintain" , vehicleCode);
//            }
            if (VehicleFileTaskType.UPLOAD.equals(fileTaskType)){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvNotInMaintain" , vehicleCode);
            }
        }else if (!vehicleWorkStatusDTO.getVehicleStatus().equals(VehicleStatus.Idle)){
            if (VehicleFileTaskType.UPGRADE.equals(fileTaskType)){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvNotInStandBy" , vehicleCode);
            }else if (VehicleFileTaskType.UPLOAD.equals(fileTaskType)){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.agv.agvNotInStandBy" , vehicleCode);
            }
        }
    }

    public VehicleFileTask getNewFileTask(Integer siteId, String vehicleCode, VehicleFileTaskType fileTaskType, String firmwareName, String fileStatus, String versionNumber, String downLoadLogName, String vehicleType, String vehicleModel){
        VehicleFileTask fileTask = new VehicleFileTask();
        fileTask.setSiteId(siteId);
        fileTask.setVehicleCode(vehicleCode);
        fileTask.setVehicleCode(vehicleCode);
        fileTask.setVehicleFileTaskType(fileTaskType);
        fileTask.setFirmwareName(firmwareName);
        fileTask.setFileStatus(fileStatus);
        fileTask.setVersionNumber(versionNumber);
        fileTask.setDownLoadLogName(downLoadLogName);
        fileTask.setVehicleType(vehicleType);
        fileTask.setVehicleModel(vehicleModel);
        return fileTask;
    }

    public String getFileDir(String vehicleCode,String vehicleType, String status,Integer siteId){
        String filePath = System.getProperty("user.home") + File.separator + "logs" + File.separator + "vehicle" + File.separator + "site" +siteId;
        if ("0".equals(status)){
            filePath = filePath + File.separator + "logs"+ File.separator + vehicleType + File.separator + vehicleCode;
        }else if ("1".equals(status)){
            filePath = filePath + File.separator + "firmware";
        }else {
            return "";
        }

//        String filePath = System.getProperty("user.home") + File.separator + "vehicle";
//        if ("0".equals(status)){
//            filePath = filePath + File.separator + "logs" + File.separator + vehicleCode;
//        }else if ("1".equals(status)){
//            filePath = filePath + File.separator + "firmware";
//        }else {
//            return "";
//        }

        File file = new File(filePath);
        if (!file.exists()) {
            file.mkdirs();
        }
        return filePath;
    }

    public List<String> getUploadFileNameList(Integer siteId){
        List<String> upLoadFileNames = new ArrayList<>();
        String filePath = getFileDir(null,null, "1",siteId);
        File targetFile = new File(filePath);
        File[] files = targetFile.listFiles();
        for (File file : files) {
            upLoadFileNames.add(file.getName());
        }
        return upLoadFileNames;
    }
}
