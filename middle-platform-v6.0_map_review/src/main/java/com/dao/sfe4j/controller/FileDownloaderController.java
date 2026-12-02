package com.dao.sfe4j.controller;

import com.dao.sfe4j.service.FileExplorerService;
import com.dao.sfe4j.vo.FileContentVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

@Controller
@RequestMapping("/dao/log-explorer")
public class FileDownloaderController {

    private FileExplorerService fileExplorerService;

    @GetMapping("/file-downloader")
    public ResponseEntity exec(@RequestParam("file") @Nullable String filePath) {
        if(filePath!=null){
            filePath = filePath.replaceAll(" ","+");
        }
        FileContentVO fileContentVO = fileExplorerService.readFile(filePath);

        try {
            return ResponseEntity
                    .status(200)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(fileContentVO.getContent().length)
                    .header("Content-Disposition", "attachment; filename=" + URLEncoder.encode( fileContentVO.getFileName(), "UTF-8"))
                    .body(fileContentVO.getContent());
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
            return null;//TODO return server error
        }
    }

    @Autowired
    public void setFileExplorerService(FileExplorerService fileExplorerService) {
        this.fileExplorerService = fileExplorerService;
    }
}
