package com.dao.common.version.controller;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.common.version.service.VersionUploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Slf4j
@RequestMapping("/dao/version")
public class VersionUploadController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VersionUploadService versionUploadService;

    @PostMapping("/uploadVersion")
    public ResponseEntity uploadVersion(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.file.notSelectFile");
        }
        String fileName = file.getOriginalFilename();
//        String filePath = vehicleFileService.getFileDir(null, "1");
//        vehicleFileService.upload(siteId, fileName, filePath, file);
        versionUploadService.uploadVersion(file);
        return new ResponseEntity(HttpStatus.OK);
    }
}
