package com.dao.onlineupgrade;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.onlineupgrade.dto.OnlineUpgradeBackUpDTO;
import com.dao.onlineupgrade.dto.OnlineUpgradeBackUpFileDTO;
import com.dao.onlineupgrade.dto.OnlineUpgradeFileDTO;
import com.dao.onlineupgrade.entity.OnlineUpgradeFileName;
import com.dao.onlineupgrade.entity.OnlineUpgradeOperateRecord;
import com.dao.onlineupgrade.entity.OnlineUpgradeOperateType;
import com.dao.onlineupgrade.entity.OnlineUpgradeType;
import com.dao.sfe4j.util.FileUtils;
import com.dao.sfe4j.vo.FileContentVO;
import com.dao.sso.entity.User;
import com.dao.translate.MessageConstant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Slf4j
public class OnlineUpgradeService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Value("${onlineUpgrade.user}")
    private String user_path;

    @Value("${onlineUpgrade.upgrade.be.path}")
    private String be_path;

    @Value("${onlineUpgrade.upgrade.be.plugin}")
    private String plugin_path;

    @Value("${onlineUpgrade.upgrade.be.okName}")
    private String be_ok;

    @Value("${onlineUpgrade.upgrade.fe.path}")
    private String fe_path;

    @Value("${onlineUpgrade.upgrade.fe.okName}")
    private String fe_ok;

    @Value("${onlineUpgrade.upgrade.fe.ui}")
    private String ui_path;

    @Value("${onlineUpgrade.upgrade.fe.help_doc}")
    private String help_doc_path;

    @Value("${onlineUpgrade.upgrade.fe.pda}")
    private String pda_path;

    @Value("${onlineUpgrade.upgrade.fe.pda_apk}")
    private String pda_apk_path;

    @Value("${onlineUpgrade.upgrade.fe.ui_plugin}")
    private String ui_plugin;

    @Value("${onlineUpgrade.backup}")
    private String backup_path;

//    @Value("${onlineUpgrade.backup.be}")
//    private String backup_be;
//
//    @Value("${onlineUpgrade.backup.fe}")
//    private String backup_fe;

    @Value("${onlineUpgrade.deployment.be.path}")
    private String deployment_be;

    @Value("${onlineUpgrade.deployment.fe.path}")
    private String deployment_fe;

    @Value("${onlineUpgrade.deployment.be.plugin}")
    private String deployment_be_plugin;

    @Value("${onlineUpgrade.deployment.fe.plugin}")
    private String deployment_fe_plugin;

    private final String deleteName = "delete";

    private final String restartName = "restart";

    @Autowired
    private OnlineUpgradeOperateRecordRepository onlineUpgradeOperateRecordRepository;


    /**
     * 根据上传的文件名来区分调用的方法 区分前后端、插件还是中台
     */
    public Set<OnlineUpgradeType> uploadDispatcher(List<File> files) throws IOException {
        if (CollectionUtils.isEmpty(files)) return null;
        Set<OnlineUpgradeType> result = new HashSet<>();
        List<File> pda_files = files.stream().filter(x -> Objects.requireNonNull(x.getName()).startsWith(OnlineUpgradeFileName.pda)).collect(Collectors.toList());
        List<File> pda_apk_files = files.stream().filter(x -> Objects.requireNonNull(x.getName()).startsWith(OnlineUpgradeFileName.pda_apk)).collect(Collectors.toList());
        List<File> helpDoc_files = files.stream().filter(x -> Objects.requireNonNull(x.getName()).startsWith(OnlineUpgradeFileName.help_doc)).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(pda_files)) {
            upload(pda_files, OnlineUpgradeType.PDA);
            result.add(OnlineUpgradeType.FE);
        }
        if (!CollectionUtils.isEmpty(pda_apk_files)) {
            upload(pda_files, OnlineUpgradeType.PDA_APK);
            result.add(OnlineUpgradeType.FE);
        }
        if (!CollectionUtils.isEmpty(helpDoc_files)) {
            upload(pda_files, OnlineUpgradeType.HELP_DOC);
            result.add(OnlineUpgradeType.FE);
        }
        //获取前端包  去除apk helpDoc
        List<File> ui_files = files.stream().filter(x -> Objects.requireNonNull(x.getName()).endsWith(OnlineUpgradeFileName.fe)
                && !pda_files.contains(x) && !pda_apk_files.contains(x) && !helpDoc_files.contains(x)).collect(Collectors.toList());

        if (!CollectionUtils.isEmpty(ui_files)) {
            List<File> plugin_files = ui_files.stream().filter(item -> Objects.requireNonNull(item.getName()).contains(OnlineUpgradeFileName.plugin)).collect(Collectors.toList());
            List<File> main_files = ui_files.stream().filter(item -> !Objects.requireNonNull(item.getName()).contains(OnlineUpgradeFileName.plugin)).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(plugin_files)) {
                upload(plugin_files, OnlineUpgradeType.UI_PLUGIN);
                moveFeDeploymentFile(plugin_files);
            }
            if (!CollectionUtils.isEmpty(main_files)) {
                upload(main_files, OnlineUpgradeType.UI);
            }
            result.add(OnlineUpgradeType.FE);
        }

        //获取后端包
        List<File> middle_files = files.stream().filter(x -> Objects.requireNonNull(x.getName()).endsWith(OnlineUpgradeFileName.be)).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(middle_files)) {
            List<File> plugin_files = middle_files.stream().filter(item -> Objects.requireNonNull(item.getName()).contains(OnlineUpgradeFileName.plugin) || Objects.requireNonNull(item.getName()).contains(OnlineUpgradeFileName.adapter)).collect(Collectors.toList());
            List<File> main_files = middle_files.stream().filter(item -> Objects.requireNonNull(item.getName()).startsWith(OnlineUpgradeFileName.middle)).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(plugin_files)) {
                upload(plugin_files, OnlineUpgradeType.PLUGIN);
                //todo  把deployment文件下面的移到 upgrade
                moveBeDeploymentFile(plugin_files);
            }
            if (!CollectionUtils.isEmpty(main_files)) {
                upload(main_files, OnlineUpgradeType.PLATFORM);
            }
            result.add(OnlineUpgradeType.BE);
        }
        return result;
    }

    /**
     * deployment 移动到upgrade
     */
    private void moveBeDeploymentFile(List<File> pluginFiles) throws IOException {

        OnlineUpgradeType targetType = OnlineUpgradeType.PLUGIN;
        OnlineUpgradeType sourceType = OnlineUpgradeType.DEPLOYMENT_PLUGIN;
        String targetPath = switchFilePath(targetType);
        String sourcePath = switchFilePath(sourceType);
        File sourceFile = new File(sourcePath);
        File[] sourceFiles = sourceFile.listFiles();
        List<File> newFiles = new ArrayList<>();
        rmsLogService.debug(null, "卸载插件targetPath[{}],sourcePath[{}],sourceFiles[{}]", targetPath, sourcePath, sourceFiles);
        for (File file : sourceFiles) {
            //如果有SNAPSHOT 取倒数第二个-  如果没有取倒数第一个 -
            String[] s = file.getName().split("-");
            StringBuilder compareName = new StringBuilder();
            if (file.getName().contains("SNAPSHOT")) {
                for (int i = 0; i < s.length - 2; i++) {
                    if (i == 0) {
                        compareName = new StringBuilder(s[0]);
                    } else {
                        compareName.append("-").append(s[i]);
                    }
                }
            } else {
                for (int i = 0; i < s.length - 1; i++) {
                    if (i == 0) {
                        compareName = new StringBuilder(s[0]);
                    } else {
                        compareName.append("-").append(s[i]);
                    }
                }
            }
            boolean flag = true;
            for (File pluginFile : pluginFiles) {
                //删除重复的 更新新的
                if (!StringUtils.isEmpty(compareName) && pluginFile.getName().contains(compareName)) {
                    flag = false;
                    break;
                }
            }
            if (flag) {
                rmsLogService.debug(null, "卸载插件添加保留文件[{}]", file);
                newFiles.add(file);
            }
        }
        rmsLogService.debug(null, "卸载插件保留文件[{}]", newFiles);
        //将需要提取的文件添加到upgrade
        if (!CollectionUtils.isEmpty(newFiles)) {
            for (File newFile : newFiles) {
                rmsLogService.debug(null, "卸载插件复制插件[{}]", newFile.getName());
                copyFile(newFile, new File(targetPath));
            }
        }
    }

    /**
     * deployment 移动到upgrade
     */
    private void moveFeDeploymentFile(List<File> pluginFiles) throws IOException {
        OnlineUpgradeType targetType = OnlineUpgradeType.UI_PLUGIN;
        OnlineUpgradeType sourceType = OnlineUpgradeType.DEPLOYMENT_UI_PLUGIN;
        String targetPath = switchFilePath(targetType);
        String sourcePath = switchFilePath(sourceType);
        File sourceFile = new File(sourcePath);
        File[] sourceFiles = sourceFile.listFiles();
        List<File> newFiles = new ArrayList<>();
        rmsLogService.debug(null, "卸载插件targetPath[{}],sourcePath[{}],sourceFiles[{}]", targetPath, sourcePath, sourceFiles);
        for (File file : sourceFiles) {
            if (!file.isDirectory() && file.getName().endsWith(OnlineUpgradeFileName.fe) && file.getName().contains(OnlineUpgradeFileName.plugin)) {
                //如果有SNAPSHOT 取倒数第二个-  如果没有取倒数第一个 -
                String[] s = file.getName().split("-");
                StringBuilder compareName = new StringBuilder();
                if (file.getName().contains("SNAPSHOT")) {
                    for (int i = 0; i < s.length - 2; i++) {
                        if (i == 0) {
                            compareName = new StringBuilder(s[0]);
                        } else {
                            compareName.append("-").append(s[i]);
                        }
                    }
                } else {
                    for (int i = 0; i < s.length - 1; i++) {
                        if (i == 0) {
                            compareName = new StringBuilder(s[0]);
                        } else {
                            compareName.append("-").append(s[i]);
                        }
                    }
                }
                boolean flag = true;
                for (File pluginFile : pluginFiles) {
                    //删除重复的 更新新的
                    if (!StringUtils.isEmpty(compareName) && pluginFile.getName().contains(compareName)) {
                        flag = false;
                        break;
                    }
                }
                if (flag) {
                    rmsLogService.debug(null, "卸载插件添加保留文件[{}]", file);
                    newFiles.add(file);
                }
            }
        }
        rmsLogService.debug(null, "卸载插件保留文件[{}]", newFiles);
        //将需要提取的文件添加到upgrade
        if (!CollectionUtils.isEmpty(newFiles)) {
            for (File newFile : newFiles) {
                rmsLogService.debug(null, "卸载插件复制插件[{}]", newFile.getName());
                copyFile(newFile, new File(targetPath));
            }
        }
    }

    /**
     * 上传系统jar包到 发布服务器
     */
    public void uploadUserFile(List<MultipartFile> file, User user) {
        //todo  过滤不匹配的文件
        String filePath = user_path + File.separator + user.getId();
        try {
            if (filePath != null) {
                File existFile = new File(filePath);
                if (!existFile.exists()) {
                    existFile.mkdirs();
                }
                File[] files = existFile.listFiles();
                if (files != null) {
                    for (File childFile : files) {
                        //如果有SNAPSHOT 取倒数第二个-  如果没有取倒数第一个 -
                        String[] s = childFile.getName().split("-");
                        StringBuilder compareName = new StringBuilder();
                        if (childFile.getName().contains("SNAPSHOT")) {
                            for (int i = 0; i < s.length - 2; i++) {
                                if (i == 0) {
                                    compareName = new StringBuilder(s[0]);
                                } else {
                                    compareName.append("-").append(s[i]);
                                }
                            }
                        } else {
                            for (int i = 0; i < s.length - 1; i++) {
                                if (i == 0) {
                                    compareName = new StringBuilder(s[0]);
                                } else {
                                    compareName.append("-").append(s[i]);
                                }
                            }
                        }
                        boolean flag = false;
                        for (MultipartFile upFile : file) {
                            //删除重复的 更新新的
                            if (!StringUtils.isEmpty(compareName) && upFile.getOriginalFilename().contains(compareName)) {
                                flag = true;
                                break;
                            }
                        }
                        if (flag) {
                            childFile.delete();
                        }
                    }
                }
                for (MultipartFile upFile : file) {
                    String currentFilePath = filePath + File.separator + upFile.getOriginalFilename();
                    File destination = new File(currentFilePath);
                    upFile.transferTo(destination);
                    rmsLogService.debug(null, "上传jar包[{}]到发布服务器[{}]目录", upFile.getOriginalFilename(), filePath);
                }
                OnlineUpgradeOperateRecord record = new OnlineUpgradeOperateRecord();
                record.setUserId(user.getId());
                record.setUserName(user.getUsername());
                record.setType(OnlineUpgradeOperateType.upload);
                List<String> fileNames = file.stream().map(MultipartFile::getOriginalFilename).collect(Collectors.toList());
                record.setFileNames(fileNames);
                onlineUpgradeOperateRecordRepository.save(record);
            }
        } catch (IOException e) {
            rmsLogService.error(null, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    /**
     * 上传系统jar包到 发布服务器
     */
    public void upload(List<File> file, OnlineUpgradeType onlineUpgradeType) {
        String filePath = switchFilePath(onlineUpgradeType);
        try {
            if (filePath != null) {
                File existFile = new File(filePath);
                if (!existFile.exists()) {
                    existFile.mkdirs();
                }
                //复制文件到 对应目录
                for (File newFile : file) {
                    rmsLogService.debug(null, "部署服务复制插件[{}]", newFile.getName());
                    copyFile(newFile, new File(filePath));
                }
            }
        } catch (Exception e) {
            rmsLogService.error(null, Util.GSON.toJson(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.GSON.toJson(e));
        }
    }

    public String switchFilePath(OnlineUpgradeType onlineUpgradeType) {
        String filePath = null;
        switch (onlineUpgradeType) {
            case PLATFORM:
                filePath = be_path;
                break;
            case PLUGIN:
                filePath = plugin_path;
                break;
            case UI:
                filePath = ui_path;
                break;
            case PDA:
                filePath = pda_path;
                break;
            case PDA_APK:
                filePath = pda_apk_path;
                break;
            case HELP_DOC:
                filePath = help_doc_path;
                break;
            case DEPLOYMENT_PLUGIN:
                filePath = deployment_be_plugin;
                break;
            case DEPLOYMENT_UI_PLUGIN:
                filePath = deployment_fe_plugin;
                break;
            case UI_PLUGIN:
                filePath = ui_plugin;
                break;
        }
        return filePath;
    }

    /**
     * 应用部署
     */
    public synchronized void deploy(User user) {
        try {
            //判断是否在发布中 如果在发布存在.ok文件直接跳过
            if (!canDeploy()) {
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
            }
            String filePath = user_path + File.separator + user.getId();
            //如果当前没有文件则推送错误
            File existFile = new File(filePath);
            if (!existFile.exists()) {
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
            }
            File[] files = existFile.listFiles();
            if (files == null || files.length == 0) {
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
            }
            List<File> newFiles = Arrays.asList(files);
            Set<OnlineUpgradeType> result = uploadDispatcher(newFiles);
            if (!CollectionUtils.isEmpty(result)) {
                for (File child : files) {
                    child.delete();
                }
                if (result.contains(OnlineUpgradeType.FE)) {
                    String path = fe_path;
                    String okName = fe_ok;
                    if (path != null && okName != null) {
                        File f = new File(path, okName);
                        if (!f.exists()) {
                            //生成ok文件
                            rmsLogService.debug(null, "部署服务开始生成.ok文件");
                            f.createNewFile();
                        } else {
                            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
                        }
                    }
                }
                if (result.contains(OnlineUpgradeType.BE)) {
                    String path = be_path;
                    String okName = be_ok;
                    if (path != null && okName != null) {
                        File f = new File(path, okName);
                        if (!f.exists()) {
                            //生成ok文件
                            rmsLogService.debug(null, "部署服务开始生成.ok文件");
                            f.createNewFile();
                        } else {
                            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
                        }
                    }
                }
                OnlineUpgradeOperateRecord record = new OnlineUpgradeOperateRecord();
                record.setUserId(user.getId());
                record.setUserName(user.getUsername());
                record.setType(OnlineUpgradeOperateType.deploy);
                if (!CollectionUtils.isEmpty(newFiles)) {
                    List<String> fileNames = newFiles.stream().map(File::getName).collect(Collectors.toList());
                    record.setFileNames(fileNames);
                }
                onlineUpgradeOperateRecordRepository.save(record);
            }
        } catch (IOException e) {
            rmsLogService.error(null, "deploy error[{}]", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), Util.getExceptionInfo(e));
        }
    }

    public boolean canDeploy() {
        boolean result = true;
        //后端ok文件
        String bePath = be_path;
        String beOk = be_ok;
        if (bePath != null && beOk != null) {
            File f = new File(bePath, beOk);
            if (f.exists()) {
                result = false;
            }
        }
        //前端ok文件
        String fePath = fe_path;
        String feOk = fe_ok;
        if (fePath != null && feOk != null) {
            File f = new File(fePath, feOk);
            if (f.exists()) {
                result = false;
            }
        }
        return result;
    }

    public Map<OnlineUpgradeType, List<OnlineUpgradeFileDTO>> getUserUploadFileNameList(String userId) throws IOException {
        Map<OnlineUpgradeType, List<OnlineUpgradeFileDTO>> upLoadFileNames = new HashMap<>();
        String filePath = user_path + File.separator + userId;
        File targetFile = new File(filePath);
        File[] files = targetFile.listFiles();
        List<OnlineUpgradeFileDTO> beFiles = new ArrayList<>();
        List<OnlineUpgradeFileDTO> feFiles = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                if (!file.isDirectory() && !file.getName().contains("ok") && !file.getName().equals(deleteName)) {
                    OnlineUpgradeFileDTO onlineUpgradeFileDTO = processFileInfo(file);
                    if (file.getName().endsWith(OnlineUpgradeFileName.be)) {
                        beFiles.add(onlineUpgradeFileDTO);
                    }
                    if (file.getName().endsWith(OnlineUpgradeFileName.fe)) {
                        feFiles.add(onlineUpgradeFileDTO);
                    }
                }
            }
        }
        beFiles.sort(Comparator.comparing(OnlineUpgradeFileDTO::getLatestModifyTime).reversed());
        feFiles.sort(Comparator.comparing(OnlineUpgradeFileDTO::getLatestModifyTime).reversed());
        upLoadFileNames.put(OnlineUpgradeType.BE, beFiles);
        upLoadFileNames.put(OnlineUpgradeType.FE, feFiles);
        return upLoadFileNames;
    }

//    public OnlineUpgradeFileDTO processFileInfo(File file) throws IOException {
//        OnlineUpgradeFileDTO onlineUpgradeFileDTO = new OnlineUpgradeFileDTO();
//        onlineUpgradeFileDTO.setFileName(file.getName());
//        Path path = file.toPath();
//        BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
//        // 创建时间
//        Instant instant = attr.creationTime().toInstant();
//        // 上次访问时间
//        //        Instant instant = attr.lastAccessTime().toInstant();
//        String format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()).format(instant);
//        onlineUpgradeFileDTO.setLatestModifyTime(format);
//        onlineUpgradeFileDTO.setSize(getPrintSize(file.length()));
//        onlineUpgradeFileDTO.setPath(path.toString());
//        return onlineUpgradeFileDTO;
//    }
//
//    public OnlineUpgradeBackUpDTO processBackUpFileInfo(File file) throws IOException {
//        OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = new OnlineUpgradeBackUpDTO();
//        onlineUpgradeBackUpDTO.setFileName(file.getName());
//        Path path = file.toPath();
//        BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
//        // 创建时间
//        Instant instant = attr.creationTime().toInstant();
//        // 上次访问时间
//        //        Instant instant = attr.lastAccessTime().toInstant();
//        String format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()).format(instant);
//        onlineUpgradeBackUpDTO.setLatestModifyTime(format);
//        onlineUpgradeBackUpDTO.setSize(getPrintSize(file.length()));
//        onlineUpgradeBackUpDTO.setPath(path.toString());
//        return onlineUpgradeBackUpDTO;
//    }

    public OnlineUpgradeFileDTO processFileInfo(File file) throws IOException {
        OnlineUpgradeFileDTO onlineUpgradeFileDTO = new OnlineUpgradeFileDTO();
        onlineUpgradeFileDTO.setFileName(file.getName());
        Path path = file.toPath();
        String format = null;
        //获取时间 从db
        List<OnlineUpgradeOperateRecord> list = onlineUpgradeOperateRecordRepository.findAllByFileNamesContains(file.getName());
        if (!CollectionUtils.isEmpty(list)) {
            OnlineUpgradeOperateRecord record = list.stream().filter(item -> OnlineUpgradeOperateType.deploy.equals(item.getType()))
                    .sorted(Comparator.comparing(OnlineUpgradeOperateRecord::getCreateTime).reversed()).findFirst().orElse(null);
            if (record != null) {
                LocalDateTime time = record.getCreateTime();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                format = time.format(formatter);
                onlineUpgradeFileDTO.setUploadUser(record.getUserName());
            }
        }
        if (format == null) {
            BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
            Instant instant = attr.creationTime().toInstant();
            format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()).format(instant);
        }
        onlineUpgradeFileDTO.setLatestModifyTime(format);
        onlineUpgradeFileDTO.setSize(getPrintSize(file.length()));
        onlineUpgradeFileDTO.setPath(path.toString());
        return onlineUpgradeFileDTO;
    }

    public OnlineUpgradeBackUpDTO processBackUpFileInfo(File file) throws IOException {
        OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = new OnlineUpgradeBackUpDTO();
        onlineUpgradeBackUpDTO.setFileName(file.getName());
        Path path = file.toPath();
        String format = null;
        //获取时间 从db
        List<OnlineUpgradeOperateRecord> list = onlineUpgradeOperateRecordRepository.findAllByFileNamesContains(file.getName());
        if (!CollectionUtils.isEmpty(list)) {
            OnlineUpgradeOperateRecord record = list.stream().filter(item -> OnlineUpgradeOperateType.deploy.equals(item.getType()))
                    .sorted(Comparator.comparing(OnlineUpgradeOperateRecord::getCreateTime).reversed()).findFirst().orElse(null);
            if (record != null) {
                LocalDateTime time = record.getCreateTime();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                format = time.format(formatter);
                onlineUpgradeBackUpDTO.setUploadUser(record.getUserName());
            }
        }
        if (format == null) {
            BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
            Instant instant = attr.creationTime().toInstant();
            format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault()).format(instant);
        }
        onlineUpgradeBackUpDTO.setLatestModifyTime(format);
        onlineUpgradeBackUpDTO.setSize(getPrintSize(file.length()));
        onlineUpgradeBackUpDTO.setPath(path.toString());
        return onlineUpgradeBackUpDTO;
    }

    public String getPrintSize(long size) {
        //如果字节数少于1024，则直接以B为单位，否则先除于1024，后3位因太少无意义
        if (size < 1024) {
            return String.valueOf(size) + "B";
        } else {
            size = size / 1024;
        }
        //如果原字节数除于1024之后，少于1024，则可以直接以KB作为单位
        //因为还没有到达要使用另一个单位的时候
        //接下去以此类推
        if (size < 1024) {
            return size + "KB";
        } else {
            size = size / 1024;
        }
        if (size < 1024) {
            //因为如果以MB为单位的话，要保留最后1位小数，
            //因此，把此数乘以100之后再取余
            size = size * 100;
            return size / 100 + "."
                    + size % 100 + "MB";
        } else {
            //否则如果要以GB为单位的，先除于1024再作同样的处理
            size = size * 100 / 1024;
            return size / 100 + "."
                    + size % 100 + "GB";
        }
    }


    /**
     * 删除上传的文件
     */
    public void deleteFile(String filePath) {
        File targetFile = new File(filePath);
        deleteChildFile(targetFile);
    }

    /**
     * 递归删除文件
     *
     * @param file
     */
    public void deleteChildFile(File file) {
        if (file.isDirectory()) {
            File[] fileList = file.listFiles();
            if (fileList != null) {
                for (File childFile : fileList) {
                    deleteChildFile(childFile);
                }
            }
            file.delete();
        } else {
            file.delete();
        }
    }

    /**
     * 删除上传的文件
     */
    public ResponseEntity downloadFile(String filePath) {
        FileContentVO fileContentVO = this.readFile(filePath);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Access-Control-Expose-Headers", "Content-disposition");
            headers.set("Content-disposition", "attachment; filename=" + URLEncoder.encode(fileContentVO.getFileName(), "UTF-8"));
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

    }

    public FileContentVO readFile(String filePath) {
        try {
            File file = new File(filePath);

            FileContentVO fileContentVO = new FileContentVO();

            fileContentVO.setFileName(file.getName());

            //文件大约100K，且文件名不是zip，则压缩
            fileContentVO.setContent(FileUtils.readToByteArray(file));

            return fileContentVO;
        } catch (IOException exp) {
            return null;
        }
    }

//    /**
//     * 查看历史备份
//     */
//    public List<OnlineUpgradeBackUpFileDTO> getBackUpList() throws IOException {
//        String bePath = backup_be;
//        String fePath = backup_fe;
//        List<OnlineUpgradeBackUpFileDTO> result = new ArrayList<>();
//        if (!StringUtils.isEmpty(bePath)) {
//            File beFile = new File(bePath);
//            //获取be的列表
//            File[] fileList = beFile.listFiles();
//            if (fileList != null) {
//                for (File file : fileList) {
//                    OnlineUpgradeBackUpFileDTO beResult = new OnlineUpgradeBackUpFileDTO();
//                    List<OnlineUpgradeBackUpDTO> beResultList = new ArrayList<>();
//                    getAllFile(file, beResultList, OnlineUpgradeType.BE);
//                    beResult.setFileName(file.getName());
//                    beResult.setPath(file.getPath());
//                    beResult.setChildren(beResultList);
//                    beResult.setType("be");
//                    if (!CollectionUtils.isEmpty(beResultList)) {
//                        beResultList.sort(Comparator.comparing(OnlineUpgradeBackUpDTO::getLatestModifyTime).reversed());
//                        beResult.setLatestModifyTime(beResultList.get(0).getLatestModifyTime());
//                    }
//                    result.add(beResult);
//                }
//            }
//        }
//        if (!StringUtils.isEmpty(fePath)) {
//            File feFile = new File(fePath);
//            //获取be的列表
//            File[] fileList = feFile.listFiles();
//            if (fileList != null) {
//                for (File file : fileList) {
//                    OnlineUpgradeBackUpFileDTO feResult = new OnlineUpgradeBackUpFileDTO();
//                    List<OnlineUpgradeBackUpDTO> feResultList = new ArrayList<>();
//                    getAllFile(file, feResultList, OnlineUpgradeType.FE);
//                    feResult.setFileName(file.getName());
//                    feResult.setPath(file.getPath());
//                    feResult.setChildren(feResultList);
//                    feResult.setType("fe");
//                    if (!CollectionUtils.isEmpty(feResultList)) {
//                        feResultList.sort(Comparator.comparing(OnlineUpgradeBackUpDTO::getLatestModifyTime).reversed());
//                        feResult.setLatestModifyTime(feResultList.get(0).getLatestModifyTime());
//                    }
//                    result.add(feResult);
//                }
//            }
//        }
//        if (!CollectionUtils.isEmpty(result)) {
//            result.sort(Comparator.comparing(OnlineUpgradeBackUpFileDTO::getLatestModifyTime, Comparator.nullsFirst(String::compareTo)).reversed());
//        }
//        return result;
//    }

    /**
     * 查看历史备份
     */
    public List<OnlineUpgradeBackUpFileDTO> getBackUpList() throws IOException {
        String path = backup_path;
        List<OnlineUpgradeBackUpFileDTO> result = new ArrayList<>();
        if (!StringUtils.isEmpty(path)) {
            File beFile = new File(path);
            //获取be的列表
            File[] fileList = beFile.listFiles();
            if (fileList != null) {
                for (File file : fileList) {
                    if (file.isDirectory()) {
                        OnlineUpgradeBackUpFileDTO beResult = new OnlineUpgradeBackUpFileDTO();
                        List<OnlineUpgradeBackUpDTO> beResultList = new ArrayList<>();
                        getBackUpFile(file, beResultList);
                        //todo 处理格式
                        beResult.setFileName(formateBackUpFileName(file.getName()));
                        beResult.setPath(file.getPath());
                        beResult.setChildren(beResultList);
//                        beResult.setType("be");
                        if (!CollectionUtils.isEmpty(beResultList)) {
                            beResultList.sort(Comparator.comparing(OnlineUpgradeBackUpDTO::getLatestModifyTime).reversed());
                            beResult.setLatestModifyTime(beResultList.get(0).getLatestModifyTime());
                        }
                        result.add(beResult);
                    }
                }
            }
        }
        if (!CollectionUtils.isEmpty(result)) {
            result.sort(Comparator.comparing(OnlineUpgradeBackUpFileDTO::getLatestModifyTime, Comparator.nullsFirst(String::compareTo)).reversed());
        }
        return result;
    }

    public String formateBackUpFileName(String name) {
        if (StringUtils.isEmpty(name) || name.length() != 14) return name;
        String result = name.substring(0, 4) + "-" + name.substring(4, 6) + "-" + name.substring(6, 8) + " " + name.substring(8, 10) + ":" + name.substring(10, 12) + ":" + name.substring(12, 14);
        return result;
    }

    public void getBackUpFile(File fileInput, List<OnlineUpgradeBackUpDTO> allFileList) throws IOException {
        // 获取文件列表
        File[] fileList = fileInput.listFiles();
        for (File file : fileList) {
            if (file.isDirectory() && file.getName().equals("fe")) {
                if (file.isDirectory()) {
                    // 递归处理文件夹
                    // 如果不想统计子文件夹则可以将下一行注释掉
                    OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                    onlineUpgradeBackUpDTO.setDirectory(true);
                    File[] childFileList = file.listFiles();
                    List<OnlineUpgradeFileDTO> children = new ArrayList<>();
                    if (childFileList != null) {
                        for (File child : childFileList) {
                            if (!child.isDirectory() && child.getName().endsWith(OnlineUpgradeFileName.fe)) {
                                OnlineUpgradeFileDTO onlineUpgradeFileDTO = processFileInfo(child);
                                children.add(onlineUpgradeFileDTO);
                            } else if (child.isDirectory()) {
                                File[] cList = child.listFiles();
                                if (cList != null) {
                                    for (File f : cList) {
                                        if (f.getName().endsWith(OnlineUpgradeFileName.fe)) {
                                            OnlineUpgradeFileDTO o = processFileInfo(f);
                                            children.add(o);
                                        }
                                    }
                                }
                            }
                        }
                    }
                    onlineUpgradeBackUpDTO.setChildren(children);
                    allFileList.add(onlineUpgradeBackUpDTO);
//                getAllFile(file, allFileList);
                } else {
                    // 如果是文件则将其加入到文件数组中
                    OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                    onlineUpgradeBackUpDTO.setDirectory(false);
                    allFileList.add(onlineUpgradeBackUpDTO);
                }
            } else if (file.isDirectory() && file.getName().equals("be")) {
                if (file.isDirectory()) {
                    // 递归处理文件夹
                    // 如果不想统计子文件夹则可以将下一行注释掉
                    OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                    onlineUpgradeBackUpDTO.setDirectory(true);
                    File[] childFileList = file.listFiles();
                    List<OnlineUpgradeFileDTO> children = new ArrayList<>();
                    if (childFileList != null) {
                        for (File child : childFileList) {
                            if (!child.isDirectory() && child.getName().endsWith(OnlineUpgradeFileName.be)) {
                                OnlineUpgradeFileDTO onlineUpgradeFileDTO = processFileInfo(child);
                                children.add(onlineUpgradeFileDTO);
                            } else if (child.isDirectory()) {
                                File[] cList = child.listFiles();
                                if (cList != null) {
                                    for (File f : cList) {
                                        if (f.getName().endsWith(OnlineUpgradeFileName.be)) {
                                            OnlineUpgradeFileDTO o = processFileInfo(f);
                                            children.add(o);
                                        }
                                    }
                                }
                            }
                        }
                    }
                    onlineUpgradeBackUpDTO.setChildren(children);
                    allFileList.add(onlineUpgradeBackUpDTO);
//                getAllFile(file, allFileList);
                } else {
                    // 如果是文件则将其加入到文件数组中
                    OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                    onlineUpgradeBackUpDTO.setDirectory(false);
                    allFileList.add(onlineUpgradeBackUpDTO);
                }
            }
        }
    }

    public void getAllFile(File fileInput, List<OnlineUpgradeBackUpDTO> allFileList, OnlineUpgradeType type) throws IOException {
        // 获取文件列表
        File[] fileList = fileInput.listFiles();
        assert fileList != null;
        String rex = null;
        if (OnlineUpgradeType.FE.equals(type)) {
            rex = OnlineUpgradeFileName.fe;
        }
        if (OnlineUpgradeType.BE.equals(type)) {
            rex = OnlineUpgradeFileName.be;
        }
        //用于过滤多余文件
        if (rex == null) return;
        for (File file : fileList) {
            if (file.isDirectory()) {
                // 递归处理文件夹
                // 如果不想统计子文件夹则可以将下一行注释掉
                OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                onlineUpgradeBackUpDTO.setDirectory(true);
                File[] childFileList = file.listFiles();
                List<OnlineUpgradeFileDTO> children = new ArrayList<>();
                if (childFileList != null) {
                    for (File child : childFileList) {
                        if (!child.isDirectory() && child.getName().endsWith(rex)) {
                            OnlineUpgradeFileDTO onlineUpgradeFileDTO = processFileInfo(child);
                            children.add(onlineUpgradeFileDTO);
                        }
                    }
                }
                onlineUpgradeBackUpDTO.setChildren(children);
                allFileList.add(onlineUpgradeBackUpDTO);
//                getAllFile(file, allFileList);
            } else {
                // 如果是文件则将其加入到文件数组中
                OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                onlineUpgradeBackUpDTO.setDirectory(false);
                allFileList.add(onlineUpgradeBackUpDTO);
            }
        }
    }


    public void getAllDeploymentFile(File fileInput, List<OnlineUpgradeBackUpDTO> allFileList, String type) throws IOException {
        // 获取文件列表
        File[] fileList = fileInput.listFiles();
        assert fileList != null;
        for (File file : fileList) {
            if (file.isDirectory()) {
                // 递归处理文件夹
                // 如果不想统计子文件夹则可以将下一行注释掉
                OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                onlineUpgradeBackUpDTO.setDirectory(true);
                File[] childFileList = file.listFiles();
                List<OnlineUpgradeFileDTO> children = new ArrayList<>();
                boolean flag = false;
                if (childFileList != null && childFileList.length > 0) {
                    for (File child : childFileList) {
                        if (!child.isDirectory() && !child.getName().contains("ok") && !child.isHidden()) {
                            if(child.getName().endsWith(OnlineUpgradeFileName.fe) || child.getName().endsWith(OnlineUpgradeFileName.be) || child.getName().endsWith(OnlineUpgradeFileName.apk)){
                                OnlineUpgradeFileDTO onlineUpgradeFileDTO = processFileInfo(child);
                                if (child.getName().startsWith("middle-platform")) {
                                    onlineUpgradeFileDTO.setSeq(1);
                                    flag = true;
                                }
                                children.add(onlineUpgradeFileDTO);
                            }
                        }
                    }
                    children.sort(Comparator.comparing(OnlineUpgradeFileDTO::getSeq).reversed());

                    onlineUpgradeBackUpDTO.setChildren(children);
                    onlineUpgradeBackUpDTO.setFileName(file.getName());
                    onlineUpgradeBackUpDTO.setPath(file.getPath());
                    onlineUpgradeBackUpDTO.setType(type);
                    allFileList.add(onlineUpgradeBackUpDTO);
                    if (flag) {
                        Collections.rotate(allFileList, 1);
                    }
                }
//                getAllFile(file, allFileList);
            } else {
                // 如果是文件则将其加入到文件数组中
                if (!file.getName().contains("ok") && !file.isHidden()) {
                    if(file.getName().endsWith(OnlineUpgradeFileName.fe) || file.getName().endsWith(OnlineUpgradeFileName.be)|| file.getName().endsWith(OnlineUpgradeFileName.apk)){
                        OnlineUpgradeBackUpDTO onlineUpgradeBackUpDTO = processBackUpFileInfo(file);
                        onlineUpgradeBackUpDTO.setDirectory(false);
                        onlineUpgradeBackUpDTO.setFileName(file.getName());
                        onlineUpgradeBackUpDTO.setPath(file.getPath());
                        onlineUpgradeBackUpDTO.setType(type);
                        allFileList.add(onlineUpgradeBackUpDTO);
                        if (file.getName().startsWith("middle-platform")) {
                            Collections.rotate(allFileList, 1);
                        }
                    }
                }
            }
        }
    }

//    /**
//     * 回退到之前发布的版本
//     */
//    public void rollBack(OnlineUpgradeBackUpFileDTO onlineUpgradeBackUpFileDTO, User user) throws IOException {
//        //重走 部署流程 判断ok文件是否存在 存在则不重复触发
//        if (onlineUpgradeBackUpFileDTO == null || StringUtils.isEmpty(onlineUpgradeBackUpFileDTO.getType())) return;
//        String type = onlineUpgradeBackUpFileDTO.getType();
//        String filePath = null;
//        String okName = null;
//        if (type.equals("be")) {
//            filePath = be_path;
//            okName = be_ok;
//            if (filePath != null && okName != null) {
//                //判断ok文件是否已生成 防止重复点击
//                File f = new File(filePath, okName);
//                if (f.exists()) {
//                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
//                } else {
//                    //走文件上传功能及应用部署
//                    copyBackUpBeFile(new File(onlineUpgradeBackUpFileDTO.getPath()), new File(filePath));
//                    //创建ok文件
//                    f.createNewFile();
//                }
//            }
//        } else if (type.equals("fe")) {
//            filePath = fe_path;
//            okName = fe_ok;
//            if (filePath != null && okName != null) {
//                //判断ok文件是否已生成 防止重复点击
//                File f = new File(filePath, okName);
//                if (f.exists()) {
//                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
//                } else {
//                    //走文件上传功能及应用部署
//                    copyBackUpFeFile(new File(onlineUpgradeBackUpFileDTO.getPath()), new File(filePath));
//                    //创建ok文件
//                    f.createNewFile();
//                }
//            }
//        }
//        OnlineUpgradeOperateRecord record = new OnlineUpgradeOperateRecord();
//        record.setUserId(user.getId());
//        record.setUserName(user.getUsername());
//        record.setType(OnlineUpgradeOperateType.rollback);
//        onlineUpgradeOperateRecordRepository.save(record);
//    }

    /**
     * 回退到之前发布的版本
     */
    public void rollBack(OnlineUpgradeBackUpFileDTO onlineUpgradeBackUpFileDTO, User user) throws IOException {
        //重走 部署流程 判断ok文件是否存在 存在则不重复触发
        if (onlineUpgradeBackUpFileDTO == null) return;
        String path = onlineUpgradeBackUpFileDTO.getPath();
        String filePath = null;
        String okName = null;
        File file = new File(path);
        File[] list = file.listFiles();
        if (list != null) {
            for (File f : list) {
                if (f.isDirectory() && f.getName().equals("be")) {
                    filePath = be_path;
                    okName = be_ok;
                    if (filePath != null && okName != null) {
                        //判断ok文件是否已生成 防止重复点击
                        File fi = new File(filePath, okName);
                        if (fi.exists()) {
                            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
                        } else {
                            //走文件上传功能及应用部署
                            copyBackUpBeFile(f, new File(filePath));
                            //创建ok文件
                            fi.createNewFile();
                        }
                    }
                } else if (f.isDirectory() && f.getName().equals("fe")) {
                    filePath = fe_path;
                    okName = fe_ok;
                    if (filePath != null && okName != null) {
                        //判断ok文件是否已生成 防止重复点击
                        File fi = new File(filePath, okName);
                        if (fi.exists()) {
                            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
                        } else {
                            //走文件上传功能及应用部署
                            copyBackUpFeFile(f, new File(filePath));
                            //创建ok文件
                            fi.createNewFile();
                        }
                    }
                }
                OnlineUpgradeOperateRecord record = new OnlineUpgradeOperateRecord();
                record.setUserId(user.getId());
                record.setUserName(user.getUsername());
                record.setType(OnlineUpgradeOperateType.rollback);
                onlineUpgradeOperateRecordRepository.save(record);
            }
        }
    }

    /**
     * 复制所有文件到新文件目录
     *
     * @param oldFile
     * @param newFile
     * @throws IOException
     */
    public void copyFile(File oldFile, File newFile) throws IOException {
        if (!newFile.exists()) {
            newFile.mkdirs();
        }
        if (oldFile.isDirectory()) {
            File[] files = oldFile.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        copyFile(file, new File(newFile.getPath(), file.getName()));
                    } else {
                        Path path = Files.copy(file.toPath(), Paths.get(newFile.getPath() + File.separator + file.getName()));
                        rmsLogService.debug(null, "复制文件[{}]成功", path.getFileName().toString());
                    }
                }
            }
        } else {
            Path path = Files.copy(oldFile.toPath(), Paths.get(newFile.getPath() + File.separator + oldFile.getName()));
            rmsLogService.debug(null, "复制文件[{}]成功", path.getFileName().toString());
        }
    }

    /**
     * 复制 后端所有文件到新文件目录
     *
     * @param oldFile
     * @param newFile
     * @throws IOException
     */
    public void copyBackUpBeFile(File oldFile, File newFile) throws IOException {
        if (!newFile.exists()) {
            newFile.mkdirs();
        }
        if (oldFile.isDirectory()) {
            File[] files = oldFile.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        copyFile(file, new File(newFile.getPath(), file.getName()));
                    } else {
                        Path path = Files.copy(file.toPath(), Paths.get(newFile.getPath() + File.separator + file.getName()));
                        rmsLogService.debug(null, "复制文件[{}]成功", path.getFileName().toString());
                    }
                }
            }
        } else {
            Path path = Files.copy(oldFile.toPath(), Paths.get(newFile.getPath() + File.separator + oldFile.getName()));
            rmsLogService.debug(null, "复制文件[{}]成功", path.getFileName().toString());
        }
    }

    /**
     * 复制前端 所有文件到新文件目录  不包含文件夹
     *
     * @param oldFile
     * @param newFile
     * @throws IOException
     */
    public void copyBackUpFeFile(File oldFile, File newFile) throws IOException {
        if (!newFile.exists()) {
            newFile.mkdirs();
        }
        if (oldFile.isDirectory()) {
            File[] files = oldFile.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!file.isDirectory()) {
                        Path path = Files.copy(file.toPath(), Paths.get(newFile.getPath() + File.separator + file.getName()));
                        rmsLogService.debug(null, "复制文件[{}]成功", path.getFileName().toString());
                    }
                }
            }
        } else {
            Path path = Files.copy(oldFile.toPath(), Paths.get(newFile.getPath() + File.separator + oldFile.getName()));
            rmsLogService.debug(null, "复制文件[{}]成功", path.getFileName().toString());
        }
    }

    /**
     * 获取当前发布版本
     */
    public Map<OnlineUpgradeType, List<OnlineUpgradeBackUpDTO>> currentRelease() throws IOException {
        String bePath = deployment_be;
        String fePath = deployment_fe;
        Map<OnlineUpgradeType, List<OnlineUpgradeBackUpDTO>> res = new HashMap<>();
        if (!StringUtils.isEmpty(bePath)) {
            List<OnlineUpgradeBackUpDTO> result = new ArrayList<>();
            File beFile = new File(bePath);
            List<OnlineUpgradeBackUpDTO> beResultList = new ArrayList<>();
            getAllDeploymentFile(beFile, beResultList, "be");
            //获取be的列表
            result.addAll(beResultList);
//            if (!CollectionUtils.isEmpty(result)) {
//                result.sort(Comparator.comparing(OnlineUpgradeBackUpDTO::getLatestModifyTime).reversed());
//            }
            res.put(OnlineUpgradeType.BE, result);
        }
        if (!StringUtils.isEmpty(fePath)) {
            List<OnlineUpgradeBackUpDTO> result = new ArrayList<>();
            File feFile = new File(fePath);
            //获取be的列表
            List<OnlineUpgradeBackUpDTO> feResultList = new ArrayList<>();
            getAllDeploymentFile(feFile, feResultList, "fe");
            result.addAll(feResultList);
//            if (!CollectionUtils.isEmpty(result)) {
//                result.sort(Comparator.comparing(OnlineUpgradeBackUpDTO::getLatestModifyTime).reversed());
//            }
            res.put(OnlineUpgradeType.FE, result);
        }
        return res;
    }

    public List<OnlineUpgradeFileDTO> getDeploymentFileList(OnlineUpgradeType onlineUpgradeType) throws IOException {
        List<OnlineUpgradeFileDTO> upLoadFileNames = new ArrayList<>();
        String filePath = switchFilePath(onlineUpgradeType);
        File sourceFile = new File(filePath);
        File[] sourceFiles = sourceFile.listFiles();
        if (sourceFiles != null) {
            // 后端插件直接拿 前端 插件取目录下plugin开头的文件
            if (OnlineUpgradeType.DEPLOYMENT_PLUGIN.equals(onlineUpgradeType)) {
                for (File file : sourceFiles) {
                    if (!file.isDirectory() && !file.getName().contains("ok") && !file.isHidden()) {
                        OnlineUpgradeFileDTO onlineUpgradeFileDTO = processFileInfo(file);
                        upLoadFileNames.add(onlineUpgradeFileDTO);
                    }
                }
            } else {
                for (File file : sourceFiles) {
                    if (!file.isDirectory() && !file.getName().contains("ok") && !file.isHidden() && file.getName().startsWith("plugin")) {
                        OnlineUpgradeFileDTO onlineUpgradeFileDTO = processFileInfo(file);
                        upLoadFileNames.add(onlineUpgradeFileDTO);
                    }
                }
            }
        }
        upLoadFileNames.sort(Comparator.comparing(OnlineUpgradeFileDTO::getLatestModifyTime).reversed());
        return upLoadFileNames;
    }

//    /**
//     * 重启服务
//     *
//     * @throws IOException
//     */
//    public void restart(User user) throws IOException {
//        String filePath = be_path;
//        String okName = be_ok;
//        String pluginPath = switchFilePath(OnlineUpgradeType.PLUGIN);
//        File pluginFile = new File(pluginPath);
//        File[] pluginFiles = pluginFile.listFiles();
//        if (pluginFiles != null) {
//            for (File file : pluginFiles) {
//                file.delete();
//            }
//        }
//        //生成ok文件
//        if (!StringUtils.isEmpty(be_path) && !StringUtils.isEmpty(be_ok)) {
//            File f = new File(filePath, okName);
//            if (!f.getParentFile().exists()) {
//                f.getParentFile().mkdirs();
//            }
//            if (!f.exists()) {
//                rmsLogService.debug(null, "重启服务生成.ok文件");
//                f.createNewFile();
//            }
//        }
//        OnlineUpgradeOperateRecord record = new OnlineUpgradeOperateRecord();
//        record.setUserId(user.getId());
//        record.setUserName(user.getUsername());
//        record.setType(OnlineUpgradeOperateType.restart);
//        onlineUpgradeOperateRecordRepository.save(record);
//    }

    /**
     * 重启服务
     *
     * @throws IOException
     */
    public void restart(User user) throws IOException {
        String filePath = be_path;
        String okName = restartName;
        String pluginPath = switchFilePath(OnlineUpgradeType.PLUGIN);
        File pluginFile = new File(pluginPath);
        File[] pluginFiles = pluginFile.listFiles();
        if (pluginFiles != null) {
            for (File file : pluginFiles) {
                file.delete();
            }
        }
        //生成ok文件
        if (!StringUtils.isEmpty(be_path) && !StringUtils.isEmpty(be_ok)) {
            File f = new File(filePath, okName);
            if (!f.getParentFile().exists()) {
                f.getParentFile().mkdirs();
            }
            if (!f.exists()) {
                rmsLogService.debug(null, "重启服务生成.ok文件");
                f.createNewFile();
            }
        }
        OnlineUpgradeOperateRecord record = new OnlineUpgradeOperateRecord();
        record.setUserId(user.getId());
        record.setUserName(user.getUsername());
        record.setType(OnlineUpgradeOperateType.restart);
        onlineUpgradeOperateRecordRepository.save(record);
    }

    /**
     * 卸载已安装的插件
     *
     * @param deleteFiles
     */
    public void unloadDispatcher(List<String> deleteFiles, User user) throws IOException {
        if (CollectionUtils.isEmpty(deleteFiles)) return;
        Set<OnlineUpgradeType> s = new HashSet<>();
        List<String> ui_files = deleteFiles.stream().filter(x -> x.endsWith(OnlineUpgradeFileName.fe)).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(ui_files)) {
            List<String> plugin_files = ui_files.stream().filter(item -> item.contains(OnlineUpgradeFileName.plugin)).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(plugin_files)) {
                copyFeUnloadFile(plugin_files);
            }
            s.add(OnlineUpgradeType.FE);
        }
        //获取后端包
        List<String> middle_files = deleteFiles.stream().filter(x -> x.endsWith(OnlineUpgradeFileName.be)).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(middle_files)) {
            List<String> plugin_files = middle_files.stream().filter(item -> item.contains(OnlineUpgradeFileName.plugin) || item.contains(OnlineUpgradeFileName.adapter)).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(plugin_files)) {
                copyBeUnloadFile(plugin_files);
            }
            s.add(OnlineUpgradeType.BE);
        }
        //生成启动.ok文件
        if (s.contains(OnlineUpgradeType.FE)) {
            String path = fe_path;
            String okName = fe_ok;
            if (path != null && okName != null) {
                File f = new File(path, okName);
                if (!f.exists()) {
                    //生成ok文件
                    rmsLogService.debug(null, "部署前端服务开始生成.ok文件");
                    f.createNewFile();
                } else {
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
                }
            }
        }
        if (s.contains(OnlineUpgradeType.BE)) {
            String path = be_path;
            String okName = be_ok;
            if (path != null && okName != null) {
                File f = new File(path, okName);
                if (!f.exists()) {
                    //生成ok文件
                    rmsLogService.debug(null, "部署后端服务开始生成.ok文件");
                    f.createNewFile();
                } else {
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_ONLINE_UPGRADE_OK_FILE_EXIST);
                }
            }
        }
        OnlineUpgradeOperateRecord record = new OnlineUpgradeOperateRecord();
        record.setUserId(user.getId());
        record.setUserName(user.getUsername());
        record.setType(OnlineUpgradeOperateType.unload);
        if (!CollectionUtils.isEmpty(deleteFiles)) {
            record.setFileNames(deleteFiles);
        }
        onlineUpgradeOperateRecordRepository.save(record);

    }

    /**
     * 复制 后端所有文件到新文件目录
     *
     * @throws IOException
     */
    public void copyBeUnloadFile(List<String> unloadFiles) throws IOException {
        rmsLogService.debug(null, "卸载插件列表[{}]", unloadFiles);
        if (!CollectionUtils.isEmpty(unloadFiles)) {
            OnlineUpgradeType targetType = OnlineUpgradeType.PLUGIN;
            ;
            OnlineUpgradeType sourceType = OnlineUpgradeType.DEPLOYMENT_PLUGIN;
            String targetPath = switchFilePath(targetType);

            String sourcePath = switchFilePath(sourceType);
            File sourceFile = new File(sourcePath);
            File[] sourceFiles = sourceFile.listFiles();
            List<File> newFiles = new ArrayList<>();
            rmsLogService.debug(null, "卸载插件targetPath[{}],sourcePath[{}],sourceFiles[{}]", targetPath, sourcePath, sourceFiles);
            for (File file : sourceFiles) {
                boolean flg = true;
                for (String unloadFile : unloadFiles) {
                    if (file.getName().contains(unloadFile)) {
                        flg = false;
                        break;
                    }
                }
                if (flg) {
                    rmsLogService.debug(null, "卸载插件添加保留文件[{}]", file);
                    newFiles.add(file);
                }
            }
            rmsLogService.debug(null, "卸载插件保留文件[{}]", newFiles);
            //将需要提取的文件添加到upgrade
            if (!CollectionUtils.isEmpty(newFiles)) {
                for (File newFile : newFiles) {
                    rmsLogService.debug(null, "卸载插件复制插件[{}]", newFile.getName());
                    copyFile(newFile, new File(targetPath));
                }
            }
            try {
                //插件全部删除生成delete文件
                if (CollectionUtils.isEmpty(newFiles)) {
                    File existFile = new File(plugin_path);
                    //如果文件夹存在再判断 存在表示上传过前端插件
                    if (existFile.exists()) {
                        File f = new File(plugin_path, deleteName);
                        if (!f.exists()) {
                            f.createNewFile();
                        }
                    }
                }
            } catch (Exception e) {
                rmsLogService.error(null, Util.getExceptionInfo(e));
            }
        }
    }

    /**
     * 复制 前端所有文件到新文件目录
     *
     * @throws IOException
     */
    public void copyFeUnloadFile(List<String> unloadFiles) throws IOException {
        rmsLogService.debug(null, "卸载前端插件列表[{}]", unloadFiles);
        if (!CollectionUtils.isEmpty(unloadFiles)) {
            OnlineUpgradeType targetType = OnlineUpgradeType.UI_PLUGIN;
            OnlineUpgradeType sourceType = OnlineUpgradeType.DEPLOYMENT_UI_PLUGIN;
            String targetPath = switchFilePath(targetType);

            String sourcePath = switchFilePath(sourceType);
            File sourceFile = new File(sourcePath);
            File[] sourceFiles = sourceFile.listFiles();
            List<File> newFiles = new ArrayList<>();
            rmsLogService.debug(null, "卸载插件targetPath[{}],sourcePath[{}],sourceFiles[{}]", targetPath, sourcePath, sourceFiles);
            for (File file : sourceFiles) {
                if (!file.isDirectory() && file.getName().endsWith(OnlineUpgradeFileName.fe) && file.getName().contains(OnlineUpgradeFileName.plugin)) {
                    boolean flg = true;
                    for (String unloadFile : unloadFiles) {
                        if (file.getName().contains(unloadFile)) {
                            flg = false;
                            break;
                        }
                    }
                    if (flg) {
                        rmsLogService.debug(null, "卸载插件添加保留文件[{}]", file);
                        newFiles.add(file);
                    }
                }
            }
            rmsLogService.debug(null, "卸载插件保留文件[{}]", newFiles);
            //将需要提取的文件添加到upgrade
            if (!CollectionUtils.isEmpty(newFiles)) {
                for (File newFile : newFiles) {
                    rmsLogService.debug(null, "卸载插件复制插件[{}]", newFile.getName());
                    copyFile(newFile, new File(targetPath));
                }
            }
            try {
                //删除前端 全删了生成delete文件
                if (CollectionUtils.isEmpty(newFiles)) {
                    File existFile = new File(ui_plugin);
                    //如果文件夹存在再判断 存在表示上传过前端插件
                    if (existFile.exists()) {
                        File f = new File(ui_plugin, deleteName);
                        if (!f.exists()) {
                            f.createNewFile();
                        }
                    }
                }
            } catch (Exception e) {
                rmsLogService.error(null, Util.getExceptionInfo(e));
            }
        }
    }

    public List<OnlineUpgradeOperateRecord> getOnlineOperateRecord() {
        List<OnlineUpgradeOperateRecord> list = onlineUpgradeOperateRecordRepository.findAll();
        if (!CollectionUtils.isEmpty(list)) {
            list.sort(Comparator.comparing(OnlineUpgradeOperateRecord::getCreateTime).reversed());
        }
        return list;
    }
}