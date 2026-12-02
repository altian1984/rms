package com.dao.resource.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.ScopeInfo;
import com.dao.matrixMap.entity.logic.LogicMapArea;
import com.google.gson.reflect.TypeToken;
import com.dao.common.log.RMSLogService;
import com.dao.init.SiteLockService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.MatrixMapService;
import com.dao.resource.dto.ResourceImportDTO;
import com.dao.resource.entity.ResourceImportRecord;
import com.dao.resource.entity.ResourceExportType;
import com.dao.resource.repository.ResourceImportRecordRepository;
import com.dao.translate.I18nService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

@Service
@Slf4j
public class ResourceExportService {
    private RMSLogService rmsLogService;
    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private SiteLockService siteLockService;

    @Autowired
    private I18nService i18nService;
    
    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private ResourceImportRecordRepository resourceImportRecordRepository;

    /**
     * 根据类名查询
     * @param classNames
     * @param siteId
     * @return
     */
    public Integer resourceExport(List<String> classNames, Integer siteId, HttpServletRequest request, HttpServletResponse response){
        BufferedWriter bufferedWriter = null;
        FileInputStream fis = null;
        ServletOutputStream os = null;
        try {
            List<ResourceImportDTO> resourceImportDTOList = new ArrayList<>();
            ResourceImportDTO resourceImportDTO;
            if (!CollectionUtils.isEmpty(classNames)){
                String jsonPath = System.getProperty("user.dir");
                File file = new File(jsonPath);
                List<String> filePathList = new ArrayList<>();
                for (String className : classNames){
                    List<String> exportJson = new ArrayList<>();
                    Query query = new Query();
                    Criteria criteria = new Criteria();
                    criteria.and("siteId").is(siteId);
                    resourceImportDTO = new ResourceImportDTO();
                    List<?> objects = null;
                    if (className.equals(ResourceExportType.Vehicle.toString())){
                        continue;
                    }
                    if (className.equals(ResourceExportType.VehicleMap.toString())){
                        className = "DaoLayout";
                        criteria.and("activeFlag").is(true);
                        query.addCriteria(criteria);
                        List<Layout> layouts = mongoTemplate.find(query, Layout.class);
                        if(!CollectionUtils.isEmpty(layouts)){
                            for (Layout layout : layouts){
                                String toJson = Util.GSON.toJson(layout);
                                exportJson.add(toJson);
                                Map<String, MatrixMap> matrixMapMap = matrixMapService.getMatrixMapBySiteAndSiteMapArea(siteId,layout.getId(),null);
                                if(!CollectionUtils.isEmpty(matrixMapMap)){
                                    List<String> matrixs = new ArrayList<>();
                                    for(MatrixMap matrixMap : matrixMapMap.values()){
                                        matrixs.add(Util.GSON.toJson(matrixMap));
                                    }

                                    String name = ResourceExportType.VehicleMap.toString();
                                    ResourceImportDTO matrixImport = new ResourceImportDTO();
                                    matrixImport.setImportJson(matrixs);
                                    matrixImport.setClassName(name);
                                    resourceImportDTOList.add(matrixImport);
                                    //String returnJson = Util.GSON.toJson(resourceImportDTOList);
                                    String returnJson = Util.GSON.toJson(matrixImport);

                                    File parentFile = file.getParentFile();
                                    if (!parentFile.getParentFile().exists()) {
                                        parentFile.getParentFile().mkdirs();
                                        parentFile.createNewFile();
                                    }
                                    File jsonFile = new File(parentFile.getPath()+"/"+name+".json");
                                    bufferedWriter = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(jsonFile), StandardCharsets.UTF_8),1024);
                                    bufferedWriter.write(returnJson);
                                    bufferedWriter.flush();
                                    filePathList.add(jsonFile.getPath());
                                }
                            }
                        }

                    }else if(className.equals(ResourceExportType.StorageModel.toString())){
                        Query newQuery = new Query();
                        Criteria noSiteCriteria = new Criteria();
                        newQuery.addCriteria(noSiteCriteria);
                        Object bean = applicationContext.getBean(className);
                        objects = mongoTemplate.find(newQuery,bean.getClass());
                    }else{
                        query.addCriteria(criteria);
                        Object bean = applicationContext.getBean(className);
                        objects = mongoTemplate.find(query, bean.getClass());
                    }


//                    if (CollectionUtils.isEmpty(objects)){//有的资源没有siteId,没有查到数据，把siteId去掉再查遍
//                        Query newQuery = new Query();
//                        Criteria noSiteCriteria = new Criteria();
//                        if (className.equals(ResourceExportType.MatrixMap.toString())){
//                            noSiteCriteria.and("activeFlag").is(true);
//                        }
//                        newQuery.addCriteria(noSiteCriteria);
//                        objects = mongoTemplate.find(newQuery, bean.getClass());
//                    }
                    if (!CollectionUtils.isEmpty(objects)){
                        for (Object classObj : objects){
                            String toJson = Util.GSON.toJson(classObj);
                            exportJson.add(toJson);
                        }
                    }
                    rmsLogService.debug(siteId, "资源[{}]导出数据[{}]",className,exportJson);
                    resourceImportDTO.setImportJson(exportJson);
                    resourceImportDTO.setClassName(className);
                    resourceImportDTOList.add(resourceImportDTO);
                    //String returnJson = Util.GSON.toJson(resourceImportDTOList);
                    String returnJson = Util.GSON.toJson(resourceImportDTO);

                    File parentFile = file.getParentFile();
                    if (!parentFile.getParentFile().exists()) {
                        parentFile.getParentFile().mkdirs();
                        parentFile.createNewFile();
                    }
                    File jsonFile = new File(parentFile.getPath()+"/"+className+".json");
                    bufferedWriter = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(jsonFile), StandardCharsets.UTF_8),1024);
                    bufferedWriter.write(returnJson);
                    bufferedWriter.flush();
                    filePathList.add(jsonFile.getPath());
                }
                String zipPath = file.getParentFile().getPath()+"/"+"resource.zip";
                this.compress(filePathList,zipPath,false);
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
                if (!CollectionUtils.isEmpty(filePathList)){
                    for (String filePath : filePathList){
                        File resourceFile = new File(filePath);
                        resourceFile.delete();
                    }
                }
            }
            return 0;
        }catch (Exception exception){
            rmsLogService.error(siteId,"导出资源异常，原因:[{}]" ,Util.getExceptionInfo(exception));
            return -1;
        }finally {
            try {
                if (bufferedWriter != null){
                    bufferedWriter.close();
                }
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
    public static int compress(List<String> filePaths, String zipFilePath,Boolean keepDirStructure) throws IOException{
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

    /**
     * 导入资源进数据库并记录
     * @param multipartFile
     * @param siteId
     * @return
     */
    public Integer resourceImport(MultipartFile multipartFile, Integer siteId, HttpServletRequest request) {
        try {
            resourceImportRecordRepository.deleteAllBySiteId(siteId);//上次的导入记录删除
            String jsonPath = System.getProperty("user.dir");
            String filename = multipartFile.getOriginalFilename();
            File file = new File(jsonPath);
            String filePath = file.getParentFile().getPath() + "/"+filename;
            File zf = new File(filePath);
            multipartFile.transferTo(zf);
            String decompressionDir = zf.getPath().replace(".zip", "");
            //解压缩
            unZipFile(zf, decompressionDir, siteId);
            //读文件
            List<String> readJson = readFiles(decompressionDir, siteId);
            if (!CollectionUtils.isEmpty(readJson)){
                String layoutId = null;
                Map<String,String> mapIds = new HashMap<>();
                List<ResourceImportRecord> resourceExportRecordList = new ArrayList<>(); //准备保存数据
                for (String data : readJson){
                    ResourceImportDTO resourceImportDTO = Util.GSON.fromJson(data, ResourceImportDTO.class);
                    //todo
//                    if (ResourceExportType.MatrixMap.toString().equals(resourceImportDTO.getClassName())){ //导入的是地图，把导入的地图激活状态设置成false
//                        List<Layout> mapList = matrixMapService.getSiteMapIdList(siteId);
//                        mapList.forEach(matrixMap -> {
//                            matrixMap.setActiveFlag(false);
//                        });
//                        mapRepository.saveAll(mapList);
//                    }
                    Object beanName = null;
                    String className = resourceImportDTO.getClassName();
                    if("Layout".equals(className)){
                        beanName = applicationContext.getBean("DaoLayout");
                    }else if("MatrixMap".equals(className)){
                        beanName = applicationContext.getBean("VehicleMap");
                    }else{
                        beanName = applicationContext.getBean(className);
                    }
                    List<String> importData = resourceImportDTO.getImportJson();
                    List<Object> beanList = new ArrayList<>();
                    Integer importCount = 0;
                    for (String jsonData : importData){
                        JSONObject jsonObject = JSONObject.parseObject(jsonData);
                        String oldSiteId = jsonObject.getString("siteId");
                        if (jsonData.contains("siteId")){
                            jsonObject.replace("siteId",siteId);
                        }
                        String oldId = Util.createId(oldSiteId);
                        String replaceId = Util.createId(siteId);
                        String oldJsonId = jsonObject.getString("id");
                        if(oldJsonId != null){
                            if(oldJsonId.startsWith(oldId)){
                                jsonObject.replace("id",oldJsonId.replaceFirst(oldId,replaceId));
                            }else if(!ResourceExportType.ResourceGroup.toString().equals(resourceImportDTO.getClassName())
                                    && !"Layout".equals(className) && !"DaoLayout".equals(className)
                                    && !"MatrixMap".equals(className) && !ResourceExportType.VehicleMap.toString().equals(className)){
                                jsonObject.remove("id");
                            }
                        }
                        if (ResourceExportType.FormTemplate.toString().equals(resourceImportDTO.getClassName())){
                            String templateId = jsonObject.getString("templateId");
                            if(templateId != null){
                                String newTemplateId = templateId.replaceFirst(oldSiteId+"_",siteId+"_");
                                jsonObject.replace("templateId",newTemplateId);
                            }
                        }
                        if (ResourceExportType.LoadSpecification.toString().equals(resourceImportDTO.getClassName())
                                || ResourceExportType.StorageModel.toString().equals(resourceImportDTO.getClassName()) ){ //如果是载具规格和储位规格，导入的code字段一样，先把老的删掉，再导入新的
                            String code = jsonObject.getString("code");
                            Query query = new Query();
                            Criteria criteria = new Criteria();
                            criteria.and("code").is(code);
                            query.addCriteria(criteria);
                            List<?> objects = mongoTemplate.find(query, beanName.getClass());
                            if (!CollectionUtils.isEmpty(objects)){ //删掉相同code的数据局
                                mongoTemplate.remove(query, beanName.getClass());
                            }
                        }

                        if (ResourceExportType.ResourceGroup.toString().equals(resourceImportDTO.getClassName())){ //资源分组因为id不统一原因不考虑id问题
                            //id处理，id是db自己生成的把id去掉，数据库自己生成，如果是拼的，把siteId换成导入进去的siteId
                            String id = jsonObject.getString("id");
                            StringBuilder newId = new StringBuilder();
                            if (id.contains("_")){ //自己拼的id
                                String[] split = id.split("_");
                                //把"_"拼回去
                                for (int i=0; i<split.length; i++){
                                    if (i == 1){
                                        split[i] = siteId.toString();
                                    }
                                    if (i != split.length-1){
                                        newId.append(split[i]).append("_");
                                    }else {
                                        newId.append(split[i]);
                                    }
                                }
                            }
                            jsonObject.replace("id", newId.toString());
                            if(jsonObject.get("members") != null){
                                JSONArray members = jsonObject.getJSONArray("members");
                                Iterator<Object> iterator = members.stream().iterator();
                                JSONArray newMembers = new JSONArray();
                                if(iterator.hasNext()){
                                    Object o = iterator.next();
                                    String memberId = String.valueOf(o);
                                    if(memberId.startsWith(oldId)){
                                        newMembers.add(memberId.replaceFirst(oldId,replaceId));
                                    }
                                }
                                if(!newMembers.isEmpty()){
                                    jsonObject.replace("members",newMembers);
                                }
                            }
                        }
                        if("Layout".equals(className) || "DaoLayout".equals(className)){
                            if(layoutId == null){
                                layoutId = ObjectId.get().toString();
                            }
                            jsonObject.replace("id",layoutId);
                            JSONObject areaList = jsonObject.getJSONObject("areaList");
                            if(areaList != null){
                                for(String key : areaList.keySet()){
                                    JSONObject logicMap = areaList.getJSONObject(key);
                                    JSONObject mapList = logicMap.getJSONObject("mapList");
                                    if(mapList != null){
                                        JSONObject newMapList = new JSONObject();
                                        for(String mapKey : mapList.keySet()){
                                            JSONObject logicMapArea = mapList.getJSONObject(mapKey);
                                            String id = logicMapArea.getString("id");
                                            if(id != null){
                                                if(!mapIds.containsKey(id)){
                                                    String newId = ObjectId.get().toString();
                                                    mapIds.put(id,newId);
                                                }
                                                logicMapArea.replace("id",mapIds.get(id));
                                                newMapList.put(mapIds.get(id),logicMapArea);
                                            }
                                        }
                                        logicMap.replace("mapList",newMapList);
                                    }
                                }
                            }
                        }
                        if("MatrixMap".equals(className) || ResourceExportType.VehicleMap.toString().equals(className)){
                            if(layoutId == null){
                                layoutId = ObjectId.get().toString();
                            }
                            jsonObject.replace("layoutId",layoutId);
                            String id = jsonObject.getString("id");
                            String newId = null;
                            if(!mapIds.containsKey(id)){
                                newId = ObjectId.get().toString();
                                mapIds.put(id,newId);
                            }else{
                                newId = mapIds.get(id);
                            }
                            jsonObject.replace("id",newId);
                            JSONObject scopeInfos = jsonObject.getJSONObject("routeMap");
                            if(scopeInfos != null){
                                for(String key : scopeInfos.keySet()){
                                    JSONObject scopeInfo = scopeInfos.getJSONObject(key);
                                    scopeInfo.replace("mapId",newId);
                                    scopeInfo.replace("id",ScopeInfo.createId(newId,scopeInfo.getString("code")));
                                    String scope = JSONObject.toJSONString(scopeInfo);
                                    Object bean = Util.GSON.fromJson(scope, ScopeInfo.class);
                                    mongoTemplate.save(bean);
                                }
                            }
                        }
                        jsonData = JSONObject.toJSONString(jsonObject);
                        Object bean = Util.GSON.fromJson(jsonData, beanName.getClass());
                        beanList.add(bean);
                        mongoTemplate.save(bean);
                        importCount ++;
                    }
                    ResourceImportRecord resourceExportRecord = new ResourceImportRecord(); //保存记录
                    resourceExportRecord.setImportTime(LocalDateTime.now());
                    resourceExportRecord.setResourceImportType(resourceImportDTO.getClassName());
                    resourceExportRecord.setImportCount(importCount);
                    resourceExportRecord.setSiteId(siteId);
                    resourceExportRecord.setImportUser(UserThreadLocalManager.getUserName());
                    resourceExportRecordList.add(resourceExportRecord);
                }
                resourceImportRecordRepository.saveAll(resourceExportRecordList);
                //初始化进内存
                Set<Integer> siteSet = new HashSet<>();
                siteSet.add(siteId);
                matrixMapService.getCachedActiveMapBySiteId(siteId);
                siteLockService.allCommonSiteMemoryInit(siteSet);
                //删除压缩包
                zf.delete();
                //删除解压后的文件夹
                deleteFileDir(decompressionDir, siteId);
            }
            return 0;
        }catch (Exception e){
            rmsLogService.error(siteId,"资源导入异常[{}]",Util.getExceptionInfo(e));
            return -1;
        }
    }

    /**
     * 删除某个文件夹及其里面的文件
     * @param documentPath
     * @param siteId
     */
    private void deleteFileDir(String documentPath, Integer siteId){
        File document = new File(documentPath);
        if(!document.exists() || !document.isDirectory()){
            rmsLogService.debug(siteId,"资源导入删除解压后的文件夹不存在]");
        }
        File[] files = document.listFiles();
        if(files != null && files.length !=0){
            for (int i=0; i<files.length; i++){
                if(files[i].isFile()){ //是文件，直接删除
                    File childFile = new File(files[i].getAbsolutePath());
                    if (childFile.exists() && childFile.isFile()){
                        childFile.delete();
                    }
                }
            }
        }
        document.delete();
    }

    /**
     * 解压zip文件
     * @param zf 压缩文件对象
     * @param decompressionDir 解压到的目录
     * @param siteId
     */
    public void unZipFile(File zf, String decompressionDir, Integer siteId){
        FileOutputStream fos = null;
        InputStream is = null;
        try {
            //创建压缩文件对象
            ZipFile zipFile = new ZipFile(zf);
            //开始解压
            Enumeration<?> entries = zipFile.entries();

            while (entries.hasMoreElements()) {
                ZipEntry entry = (ZipEntry) entries.nextElement();
                // 如果是文件夹，就创建个文件夹
                if (entry.isDirectory()) {
                    zf.mkdirs();
                } else {
                    // 如果是文件，就先创建一个文件，然后用io流把内容copy过去
                    File targetFile = new File(decompressionDir + "/" + entry.getName());
                    // 保证这个文件的父文件夹必须要存在
                    if (!targetFile.getParentFile().exists()) {
                        targetFile.getParentFile().mkdirs();
                    }
                    targetFile.createNewFile();
                    // 将压缩文件内容写入到这个文件中
                    is = zipFile.getInputStream(entry);
                    fos = new FileOutputStream(targetFile);
                    int len;
                    byte[] buf = new byte[1024];
                    while ((len = is.read(buf)) != -1) {
                        fos.write(buf, 0, len);
                    }
                }
            }
        }catch(Exception e){
            rmsLogService.error(siteId, "资源导入解压异常[{}]",Util.getExceptionInfo(e));
        }finally {
            // 关流顺序，先打开的后关闭
            try {
                fos.close();
                is.close();
            } catch (IOException e) {
                rmsLogService.error(siteId, "资源导入IO异常[{}]",Util.getExceptionInfo(e));
            }
        }
    }

    /**
     * 读取目录下的文件
     * @param inputFile 要读取的目录
     * @param siteId
     * @return
     */
    public List<String> readFiles(String inputFile, Integer siteId) {
        List<String> readJson = new ArrayList<>();
        try {
            File srcFile = new File(inputFile);
            if (srcFile.isDirectory()) { //判断时候文件夹
                File next[] = srcFile.listFiles(); //读取文件下的文件
                for (int i = 0; i < next.length; i++) {
                    if(!next[i].isDirectory()){ //判断是否目录
                        BufferedReader br = new BufferedReader(new FileReader(next[i]));
                        List<String> arr1 = new ArrayList<>();
                        String contentLine ;
                        while ((contentLine = br.readLine()) != null) {
                            JSONObject js = JSONObject.parseObject(contentLine);
                            arr1.add(contentLine);
                        }
                        readJson.addAll(arr1);
                    }
                }
            }

        }catch (Exception e){
            rmsLogService.error(siteId, "资源导入读取解压的文件出错[{}]", Util.getExceptionInfo(e));
        }
        return readJson;
    }


    /**
     * 校验
     * @return
     */
    public Integer checkResourceIsRepeat(String importJson, Integer siteId){
        List<ResourceImportDTO> resourceImportDTOList = Util.GSON.fromJson(importJson, new TypeToken<List<ResourceImportDTO>>() {
        }.getType());
        boolean isRepeat = false;
        if (!CollectionUtils.isEmpty(resourceImportDTOList)){
            for (ResourceImportDTO resourceImportDTO : resourceImportDTOList){
                List<String> importData = resourceImportDTO.getImportJson();
                Object beanName = applicationContext.getBean(resourceImportDTO.getClassName());
                for (String jsonData : importData){
                    JSONObject jsonObject = JSONObject.parseObject(jsonData);
                    String id = jsonObject.getString("id");
                    Query query = new Query();
                    Criteria criteria = new Criteria();
                    if (id.contains("_")){//自己拼的id
                        String newId = "";
                        String[] split = id.split("_");
                        //把"_"拼回去
                        for (int i=0; i<split.length; i++){
                            if (i == 1){
                                split[i] = siteId.toString();
                            }
                            if (i != split.length-1){
                                newId += split[i] +"_";
                            }else {
                                newId += split[i];
                            }
                        }
                        criteria.and("id").is(newId);
                    }else {
                        criteria.and("id").is(id);
                    }
                    query.addCriteria(criteria);
                    jsonData = JSONObject.toJSONString(jsonObject);
                    Object bean = Util.GSON.fromJson(jsonData, beanName.getClass());
                    List<?> objects = mongoTemplate.find(query, bean.getClass());
                    if (!CollectionUtils.isEmpty(objects)){
                        isRepeat = true;
                        break;
                    }
                }
            }
        }
        if (isRepeat){
            return -1;
        }else {
            return 0;
        }
    }

    /**
     * 获取导出资源
     * @return
     */
    public Map<ResourceExportType, String> getExportResource() {
        List<ResourceExportType> resourceExportTypeList = Arrays.asList(ResourceExportType.values());
        String key = "platform.resource.";
        Map<ResourceExportType, String> exportTypeStringMap = new HashMap<>();
        for (ResourceExportType resourceExportType : resourceExportTypeList){
            String translate = i18nService.getValueFromI18n(key + resourceExportType.toString());
            exportTypeStringMap.put(resourceExportType, translate);
        }
        return exportTypeStringMap;
    }

    /**
     * 查询导入记录
     * @param siteId
     * @return
     */
    public List<ResourceImportRecord> getImportResourceRecord(Integer siteId) {
        return resourceImportRecordRepository.findAllBySiteId(siteId);
    }
}
