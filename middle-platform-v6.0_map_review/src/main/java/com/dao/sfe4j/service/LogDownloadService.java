package com.dao.sfe4j.service;

import com.dao.common.log.RMSLogService;
import com.dao.entity.load.Load;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.load.LoadCirculationRecord;
import com.dao.load.LoadCirculationSearchParam;
import com.dao.load.LoadRepository;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapRepository;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.ScopeRepository;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.LogicMapArea;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.onlineupgrade.OnlineUpgradeService;
import com.dao.onlineupgrade.dto.OnlineUpgradeBackUpDTO;
import com.dao.onlineupgrade.dto.OnlineUpgradeFileDTO;
import com.dao.onlineupgrade.entity.OnlineUpgradeType;
import com.dao.sfe4j.configuration.Sfe4jConfiguration;
import com.dao.sfe4j.dto.FileDownloadDTO;
import com.dao.sfe4j.vo.FileContentVO;
import com.dao.task.TaskService;
import com.dao.task.entity.VehicleTask;
import com.dao.util.CompressionUtil;
import com.dao.util.DateUtil;
import com.dao.util.Util;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class LogDownloadService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskService taskService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private MatrixMapRepository matrixMapRepository;

    @Autowired
    private ScopeRepository scopeRepository;

    @Autowired
    private Sfe4jConfiguration sfe4jConfiguration;

    @Autowired
    private OnlineUpgradeService onlineUpgradeService;


    public FileContentVO downloads(FileDownloadDTO fileDownloadDTO, HttpServletRequest request, HttpServletResponse response){
        Integer siteId = fileDownloadDTO.getSiteId();
        FileInputStream fis = null;
        ServletOutputStream os = null;
        try {
            String name = fileDownloadDTO.getName();
            LocalDateTime startTime = fileDownloadDTO.getStartTime();
            LocalDateTime endTime = fileDownloadDTO.getEndTime();
            if(siteId == null || startTime == null || endTime == null){
                return null;
            }
            long currentTime = System.currentTimeMillis();
            String jsonPath = System.getProperty("user.dir");
            File file = new File(jsonPath);


            long start = startTime.toInstant(ZoneOffset.of("+8")).toEpochMilli();
            long end = endTime.toInstant(ZoneOffset.of("+8")).toEpochMilli();

            Map<String, VehicleTask> vehicleTaskMap = null;
            Map<String, VehicleInfo> vehicleInfoMap = null;
            Map<String, Load> loadMap = null;
            Map<String, LoadCirculationRecord> loadCirculationRecordMap = null;
            Layout layout = getLayout(siteId,start);
            Map<String, MatrixMap> mapHistoryMap = getMatrixMaps(siteId,start,layout);
            List<String> filePaths = new ArrayList<>();

            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<String> taskIds = fileDownloadDTO.getTaskIds();
            if(!CollectionUtils.isEmpty(taskIds)){
                vehicleTaskMap = new HashMap<>();
                for(String taskId : taskIds){
                    VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                    if(vehicleTask == null){
                        vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                        if(vehicleTask == null){
                            vehicleTask = taskService.getTaskHistoryById(taskId);
                        }
                    }
                    vehicleTaskMap.put(taskId,vehicleTask);
                }
            }
            List<String> vehicleCodes = fileDownloadDTO.getVehicleCodes();
            if(!CollectionUtils.isEmpty(vehicleCodes)){
                List<VehicleInfo> vehicleInfos = vehicleService.getVehicleInfoBySiteId(siteId);
                vehicleInfoMap = vehicleInfos.stream().filter(v->vehicleCodes.contains(v.getVehicleCode())).collect(Collectors.toMap(VehicleInfo::getVehicleCode, Function.identity(),(k1,k2)->k1));
            }
            //todo 设备

            List<String> loadCodes = fileDownloadDTO.getLoadCodes();
            if(!CollectionUtils.isEmpty(loadCodes)){
                List<Load> loadList = loadRepository.findAllBySiteId(siteId);
                loadMap = loadList.stream().filter(l->loadCodes.contains(l.getLoadCode())).collect(Collectors.toMap(Load::getLoadCode,Function.identity(),(k1,k2)->k1));
                LoadCirculationSearchParam param = new LoadCirculationSearchParam();
                param.setSize(500);
                param.setCreateTimeStart(fileDownloadDTO.getStartTime());
                param.setCreateTimeEnd(fileDownloadDTO.getEndTime());
                try {
                    List<LoadCirculationRecord> loadCirculationRecords = loadService.getLoadCirculation(param).getList();
                    loadCirculationRecordMap = loadCirculationRecords.stream().filter(l->loadCodes.contains(l.getLoadCode())).collect(Collectors.toMap(LoadCirculationRecord::getLoadCode,Function.identity(),(k1,k2)->k1));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            String data = DateUtil.format(startTime,DateUtil.NORMAL_DATE_PATTERN);

            String baseLogPath = sfe4jConfiguration.getBaseDirPath()+File.separator+"site"+siteId;


            File currentDirectory = new File(baseLogPath);
            getLogFiles(currentDirectory,filePaths,start,end,fileDownloadDTO);

//        try {
//            Map<OnlineUpgradeType, List<OnlineUpgradeBackUpDTO>> onlineUpgradeTypeListMap = onlineUpgradeService.currentRelease();
//            if(onlineUpgradeTypeListMap != null){
//                List<OnlineUpgradeBackUpDTO> onlineUpgradeBackUpDTOS = onlineUpgradeTypeListMap.get(OnlineUpgradeType.BE);
//                if(!CollectionUtils.isEmpty(onlineUpgradeBackUpDTOS)){
//                    for(OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO : onlineUpgradeBackUpDTOS){
//                        String fileName = onlineUpgradeBackUpDTO.getFileName();
//                        if(fileName.contains("middle-platform")){
//                            fileName = "middle-platform";
//                            if(CollectionUtils.isEmpty(jarMessages) || jarMessages.contains(fileName)){
//                                String path = baseLogPath+File.separator+fileName+File.separator+"error";
//                                File currentDirectory = new File(path);
//                                File[] childFiles = currentDirectory.listFiles();
//                                if(childFiles != null){
//                                    for(File file : childFiles){
//                                        long time = file.lastModified();
//                                        if(start <= time && time <= end){
//                                            filePaths.add(file.getPath());
//                                        }
//                                    }
//                                }
//                            }
//                        }else if(onlineUpgradeBackUpDTO.getChildren() != null){
//                            for(OnlineUpgradeFileDTO onlineUpgradeFileDTO : onlineUpgradeBackUpDTO.getChildren()){
//                                fileName = onlineUpgradeFileDTO.getFileName();
//                                fileName = fileName.replace(".jar","");
//
//                                if(CollectionUtils.isEmpty(jarMessages) || jarMessages.contains(fileName)){
//                                    String path;
//                                    if(fileName.contains("adapter")){
//                                        path = baseLogPath+File.separator+"adapter"+File.separator+fileName+File.separator+"error";
//                                    }else{
//                                        path = baseLogPath+File.separator+fileName+File.separator+"error";
//                                    }
//
//                                    File currentDirectory = new File(path);
//                                    File[] childFiles = currentDirectory.listFiles();
//                                    if(childFiles != null){
//                                        for(File file : childFiles){
//                                            long time = file.lastModified();
//                                            if(start <= time && time <= end){
//                                                filePaths.add(file.getPath());
//                                            }
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                    }
//                }
//            }
//        } catch (IOException e) {
//            e.printStackTrace();
//        }

            if(!CollectionUtils.isEmpty(vehicleTaskMap)){
                for(Map.Entry<String,VehicleTask> entry : vehicleTaskMap.entrySet()){
                    String taskId = entry.getKey();
                    String fileName = "task-"+taskId;
                    String filePath = writeFile(file,fileName,entry.getValue());
                    if(filePath != null){
                        filePaths.add(filePath);
                    }
                }
            }

            if(!CollectionUtils.isEmpty(vehicleInfoMap)){
                for(Map.Entry<String,VehicleInfo> entry : vehicleInfoMap.entrySet()){
                    String vehicleCode = entry.getKey();
                    String fileName = "vehicle-"+vehicleCode;
                    String filePath = writeFile(file,fileName,entry.getValue());
                    if(filePath != null){
                        filePaths.add(filePath);
                    }
                }
            }

            if(!CollectionUtils.isEmpty(loadMap)){
                for(Map.Entry<String,Load> entry : loadMap.entrySet()){
                    String loadCode = entry.getKey();
                    String fileName = "load-"+loadCode;
                    String filePath = writeFile(file,fileName,entry.getValue());
                    if(filePath != null){
                        filePaths.add(filePath);
                    }
                }
            }

            if(!CollectionUtils.isEmpty(loadCirculationRecordMap)){
                for(Map.Entry<String,LoadCirculationRecord> entry : loadCirculationRecordMap.entrySet()){
                    String loadCode = entry.getKey();
                    String fileName = "loadRecord-"+loadCode;
                    String filePath = writeFile(file,fileName,entry.getValue());
                    if(filePath != null){
                        filePaths.add(filePath);
                    }
                }
            }

            String layoutFileName = "layout";
            String layoutPath = writeFile(file,layoutFileName,layout);
            if(layoutPath != null){
                filePaths.add(layoutPath);
            }

            String mapFileName = "matrixMap";
            String mapFile = writeFile(file,mapFileName,mapHistoryMap);
            if(mapFile != null){
                filePaths.add(mapFile);
            }

            FileContentVO fileContentVO = new FileContentVO();
            fileContentVO.setFileName(fileDownloadDTO.getName());


            String zipPath = file.getParentFile().getPath()+"/"+fileContentVO.getFileName()+".zip";

            this.compress(filePaths,zipPath,false);
            response.setContentType("application/octet-stream");
            String fileName = URLEncoder.encode("resource.zip", "UTF-8");
            response.addHeader("Content-disposition", "attachment;filename="+fileName);
            os = response.getOutputStream();
            File zipFile = new File(zipPath);
            fis = new FileInputStream(zipFile);
            int len;
            byte[] buffer = new byte[8192];
            while ((len = fis.read(buffer)) > 0) {
                os.write(buffer, 0, len);
                os.flush();
            }
            //删掉本地的资源
            zipFile.delete();
            if (!CollectionUtils.isEmpty(filePaths)){
                for (String filePath : filePaths){
                    File resourceFile = new File(filePath);
                    resourceFile.delete();
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"导出资源异常，原因:[{}]" ,Util.getExceptionInfo(e));
        }finally {
            try {
                if (os != null){
                    os.close();
                }
                if(fis != null){
                    fis.close();
                }
            }catch (IOException e){
                rmsLogService.error(siteId,"资源导出IO异常，原因[{}]",Util.getExceptionInfo(e));
            }
        }

        return null;
    }

    public void getLogFiles(File file,List<String> filePaths,long start,long end,FileDownloadDTO fileDownloadDTO){
        if(file.isDirectory()){
            File[] childFiles = file.listFiles();
            if(childFiles != null){
                for(File child : childFiles){
                    getLogFiles(child,filePaths,start,end,fileDownloadDTO);
                }
            }
        }else{
            if(start <= file.lastModified() && file.lastModified() <= end){
                String name = file.getName();
                if(name.startsWith("error")){
                    filePaths.add(file.getPath());
                }
                if(name.startsWith("trace") && fileDownloadDTO.isTraceMessage()){
                    filePaths.add(file.getPath());
                }
                if(name.startsWith("info") && fileDownloadDTO.isInfoMessage()){
                    filePaths.add(file.getPath());
                }
                if(name.startsWith("debug") && fileDownloadDTO.isDebugMessage()){
                    filePaths.add(file.getPath());
                }
            }
        }
    }

    public Layout getLayout(Integer siteId,Long time){
        Query historyQuery = new Query();
        Criteria criteria     = new Criteria();
        criteria.and("siteId").is(siteId);
        Instant instant       = Instant.ofEpochMilli(time);
        LocalDateTime localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
        criteria.and("editedDate").gte(localDateTime);

        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "editedDate"));
        Sort sort = Sort.by(orders);
        historyQuery.with(sort);
        historyQuery.addCriteria(criteria);

        List<LayoutHistory> layouts = mongoTemplate.find(historyQuery, LayoutHistory.class);
        Layout layout = null;
        if (CollectionUtils.isEmpty(layouts)) {
            layout = mapService.getActiveMapBySiteId(siteId);
        } else {
            LayoutHistory layoutHistory = layouts.get(0);
            try {
                String zip = CompressionUtil.decompress(layoutHistory.getLayoutZip());
                layout = Util.GSON.fromJson(zip, Layout.class);
            } catch (IOException e) {
                rmsLogService.error(siteId, e, e.getMessage());
            }
        }
        return layout;
    }


    public Map<String, MatrixMap> getMatrixMaps(Integer siteId, Long time, Layout layout) {
        Query historyQuery = new Query();
        Criteria criteria     = new Criteria();
        criteria.and("siteId").is(siteId);
        Instant instant       = Instant.ofEpochMilli(time);
        LocalDateTime localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
        criteria.and("editedDate").gte(localDateTime);

        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "editedDate"));
        Sort sort = Sort.by(orders);
        historyQuery.with(sort);
        historyQuery.addCriteria(criteria);

        Map<String, MatrixMap> mapHistoryMap = new HashMap<>();
        if (layout != null && !CollectionUtils.isEmpty(layout.getAreaList())) {
            List<MapHistory> mapHistories = mongoTemplate.find(historyQuery, MapHistory.class);
            for (MapHistory mapHistory : mapHistories) {
                if (!mapHistoryMap.containsKey(mapHistory.getMapId())) {
                    try {
                        String    zip       = CompressionUtil.decompress(mapHistory.getMatrixMapZip());
                        MatrixMap matrixMap = Util.GSON.fromJson(zip, MatrixMap.class);
                        mapHistoryMap.put(mapHistory.getMapId(), matrixMap);
                    } catch (IOException e) {
                        rmsLogService.error(siteId, e, e.getMessage());
                    }
                }
            }
            for (LogicMap logicMap : layout.getAreaList().values()) {
                if (logicMap.getMapList() != null) {
                    Map<String, LogicMapArea> logicMapAreaMap = logicMap.getMapList();
                    for (LogicMapArea logicMapArea : logicMapAreaMap.values()) {
                        String mapId = logicMapArea.getId();
                        if (mapHistoryMap.containsKey(mapId)) {
                            MatrixMap matrixMap = mapHistoryMap.get(mapId);
                            logicMapArea.setRouteMap(matrixMap.getScopeMap());
                        } else {
                            MatrixMap matrixMap = matrixMapRepository.findById(mapId).orElse(null);
                            if (matrixMap != null) {
                                logicMapArea.setRouteMap(matrixMap.getScopeMap());
                                List<ScopeInfo>        scopeInfos   = scopeRepository.findByMapId(mapId);
                                Map<String, ScopeInfo> scopeInfoMap = new HashMap<>();
                                for (ScopeInfo scopeInfo : scopeInfos) {
                                    scopeInfoMap.put(scopeInfo.getCode(), scopeInfo);
                                }
                                matrixMap.setRouteMap(scopeInfoMap);
                                mapHistoryMap.put(mapId, matrixMap);
                            }
                        }
                    }
                }
            }
        }
        return mapHistoryMap;
    }

    public String writeFile(File baseFile,String fileName,Object o){
        BufferedWriter bufferedWriter = null;
        try {
            File parentFile = baseFile.getParentFile();
            if (!parentFile.getParentFile().exists()) {
                parentFile.getParentFile().mkdirs();
                parentFile.createNewFile();
            }
            File jsonFile = new File(parentFile.getPath()+"/"+fileName+".json");

            bufferedWriter = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(jsonFile), StandardCharsets.UTF_8),1024);
            bufferedWriter.write(Util.GSON.toJson(o));
            bufferedWriter.flush();
            return jsonFile.getPath();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if(bufferedWriter != null){
                try {
                    bufferedWriter.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return null;
    }

    public static void downloadFiles(List<String> fileList, String outputZipFileName){
        try {
            File outputZipFile = new File(outputZipFileName);
            FileOutputStream fos = new FileOutputStream(outputZipFile);
            ZipOutputStream zos = new ZipOutputStream(fos);

            for (String fileName : fileList) {
                File file = new File(fileName);
                FileInputStream fis = new FileInputStream(file);
                ZipEntry zipEntry = new ZipEntry(file.getName());
                zos.putNextEntry(zipEntry);

                byte[] buffer = new byte[1024];
                int length;
                while ((length = fis.read(buffer)) > 0) {
                    zos.write(buffer, 0, length);
                }
                fis.close();
                zos.closeEntry();
            }

            zos.close();
            fos.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * @Title: compress
     * @Description: TODO
     * @param filePaths 需要压缩的文件地址列表（绝对路径）
     * @param zipFilePath 需要压缩到哪个zip文件（无需创建这样一个zip，只需要指定一个全路径）
     * @param keepDirStructure 压缩后目录是否保持原目录结构
     * @throws IOException
     * @return int   压缩成功的文件个数
     */
    public int compress(List<String> filePaths, String zipFilePath,Boolean keepDirStructure) throws IOException{
        byte[] buf = new byte[1024];
        File zipFile = new File(zipFilePath);
        //zip文件不存在，则创建文件，用于压缩
        if(!zipFile.exists())
            zipFile.createNewFile();
        int fileCount = 0;//记录压缩了几个文件？
        try {

            ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile));
            for(int i = 0; i < filePaths.size(); i++){
                String relativePath = filePaths.get(i);
                if(StringUtils.isEmpty(relativePath)){
                    continue;
                }
                File sourceFile = new File(relativePath);//绝对路径找到file
                if(sourceFile == null || !sourceFile.exists()){
                    continue;
                }

                FileInputStream fis = new FileInputStream(sourceFile);
                if(keepDirStructure!=null && keepDirStructure){
                    //保持目录结构
                    zos.putNextEntry(new ZipEntry(relativePath));
                }else{
                    //直接放到压缩包的根目录
                    zos.putNextEntry(new ZipEntry(sourceFile.getName()));
                }
                //System.out.println("压缩当前文件："+sourceFile.getName());
                int len;
                while((len = fis.read(buf)) > 0){
                    zos.write(buf, 0, len);
                }
                zos.closeEntry();
                fis.close();
                fileCount++;
            }
            zos.close();
            //System.out.println("压缩完成");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fileCount;
    }
}
