package com.dao.sfe4j.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.sfe4j.dto.FileDownloadDTO;
import com.dao.sfe4j.service.LogDownloadService;
import com.dao.sfe4j.vo.FileContentVO;
import com.dao.util.AssertUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

@Controller
@RequestMapping("/dao/logAnalysis")
public class LogDownloaderController {

    @Autowired
    private LogDownloadService logDownloadService;

    @PostMapping("/download")
    public void exec(@RequestBody FileDownloadDTO fileDownloadDTO, HttpServletRequest request, HttpServletResponse response) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        fileDownloadDTO.setSiteId(siteId);
        logDownloadService.downloads(fileDownloadDTO,request,response);
    }
}
