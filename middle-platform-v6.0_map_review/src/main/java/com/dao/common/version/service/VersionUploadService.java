package com.dao.common.version.service;

import com.dao.common.log.RMSLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@Component
@Slf4j
public class VersionUploadService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    public void uploadVersion(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        //String filePath = vehicleFileService.getFileDir(null, "1");
        String filePath = "/Users/mushiny/Desktop/test";
        String fullFilePath = filePath + File.separator + fileName;
        File destination = new File(fullFilePath);
        try {
            file.transferTo(destination);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
