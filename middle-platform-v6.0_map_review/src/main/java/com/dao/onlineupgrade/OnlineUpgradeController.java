package com.dao.onlineupgrade;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.onlineupgrade.dto.OnlineUpgradeBackUpDTO;
import com.dao.onlineupgrade.dto.OnlineUpgradeBackUpFileDTO;
import com.dao.onlineupgrade.dto.OnlineUpgradeFileDTO;
import com.dao.onlineupgrade.entity.OnlineUpgradeOperateRecord;
import com.dao.onlineupgrade.entity.OnlineUpgradeType;
import com.dao.sso.entity.User;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 服务在线升级接口
 * 1.upload  服务器添加个人目录用于暂存当前账号上传的前后端包，查询时查询当前账号的
 * 2.deploy  发布时将当前账号上传的更新包放到对应的系统前后端upgrade目录 并将已存在的插件目录过滤当前上传目录没有的 拉到更新目录
 * 3.unload  接口接受前后端需要卸载的插件，从deployment的插件目录剔除当前需要卸载的文件其余copy到upgrade文件夹并发布
 */
@RestController
@Slf4j
@RequestMapping("/dao/onlineUpgrade")
public class OnlineUpgradeController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private OnlineUpgradeService onlineUpgradeService;

    /**
     * 在线升级 上传文件到升级服务器位置
     */
    @PostMapping("/upload")
    public ResponseEntity upload(MultipartHttpServletRequest request) {
        List<MultipartFile> files = request.getFiles("file");
        AssertUtils.checkMandatoryFailed(files, "file");
        User user = UserThreadLocalManager.getUser();
        if (CollectionUtils.isEmpty(files)) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.file.notSelectFile");
        }
        onlineUpgradeService.uploadUserFile(files, user);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 在线升级 生成ok文件
     */
    @GetMapping("/deploy")
    public ResponseEntity deploy() {
        User user = UserThreadLocalManager.getUser();
        onlineUpgradeService.deploy(user);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 卸载插件
     */
    @PostMapping("/unload")
    public ResponseEntity unload(@RequestBody List<String> deleteFiles) throws IOException {
        User user = UserThreadLocalManager.getUser();
        onlineUpgradeService.unloadDispatcher(deleteFiles, user);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查看上传的文件
     */
    @GetMapping("/getUploadFileList")
    public ResponseEntity getUploadFileList() throws IOException {
        User user = UserThreadLocalManager.getUser();
        String userId = user.getId();
        Map<OnlineUpgradeType, List<OnlineUpgradeFileDTO>> files = onlineUpgradeService.getUserUploadFileNameList(userId);
        return new ResponseEntity(files, HttpStatus.OK);
    }

    /**
     * 删除文件
     */
    @PostMapping("/deleteFile")
    public ResponseEntity deleteFile(@RequestBody OnlineUpgradeFileDTO onlineUpgradeFileDTO) {
        AssertUtils.checkMandatoryFailed(onlineUpgradeFileDTO.getPath(), "path");
        onlineUpgradeService.deleteFile(onlineUpgradeFileDTO.getPath());
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取备份文件列表
     */
    @PostMapping("/getBackUpList")
    public ResponseEntity<OnlineUpgradeBackUpFileDTO> getBackUpList() throws IOException {
        List<OnlineUpgradeBackUpFileDTO> result = onlineUpgradeService.getBackUpList();
        return new ResponseEntity(result, HttpStatus.OK);
    }

    /**
     * 删除文件
     */
    @PostMapping("/downloadFile")
    public ResponseEntity downloadFile(@RequestBody OnlineUpgradeFileDTO onlineUpgradeFileDTO) {
        AssertUtils.checkMandatoryFailed(onlineUpgradeFileDTO.getPath(), "path");
        ResponseEntity responseEntity = onlineUpgradeService.downloadFile(onlineUpgradeFileDTO.getPath());
        return responseEntity;
    }

    /**
     * 回退
     */
    @PostMapping("/rollBack")
    public ResponseEntity rollBack(@RequestBody OnlineUpgradeBackUpFileDTO onlineUpgradeBackUpFileDTO) throws IOException {
        AssertUtils.checkMandatoryFailed(onlineUpgradeBackUpFileDTO.getPath(), "path");
        User user = UserThreadLocalManager.getUser();
        onlineUpgradeService.rollBack(onlineUpgradeBackUpFileDTO, user);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取当前发布版本
     */
    @GetMapping("/currentRelease")
    public ResponseEntity currentRelease() {
        try {
            Map<OnlineUpgradeType, List<OnlineUpgradeBackUpDTO>> result = onlineUpgradeService.currentRelease();
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(null, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取deployment中发布文件 并复制到upgrade
     */
    @GetMapping("/getDeploymentFileList")
    public ResponseEntity<OnlineUpgradeFileDTO> getDeploymentFileList(@RequestParam OnlineUpgradeType onlineUpgradeType) {
        try {
            List<OnlineUpgradeFileDTO> files = onlineUpgradeService.getDeploymentFileList(onlineUpgradeType);
            return new ResponseEntity(files, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(null, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取deployment中发布文件 并复制到upgrade
     */
    @GetMapping("/restart")
    public ResponseEntity restart() {
        try {
            User user = UserThreadLocalManager.getUser();
            onlineUpgradeService.restart(user);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(null, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取操作记录
     */
    @GetMapping("/getOnlineOperateRecord")
    public ResponseEntity<OnlineUpgradeOperateRecord> getOnlineOperateRecord() {
        List<OnlineUpgradeOperateRecord> result = onlineUpgradeService.getOnlineOperateRecord();
        return new ResponseEntity(result, HttpStatus.OK);
    }
}
