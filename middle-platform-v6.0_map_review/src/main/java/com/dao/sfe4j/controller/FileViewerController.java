package com.dao.sfe4j.controller;

import com.dao.sfe4j.service.FileExplorerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

@Controller
@RequestMapping("/dao/log-explorer")
public class FileViewerController {

    private FileExplorerService fileExplorerService;

    @GetMapping("/file-viewer")
    public ModelAndView exec(@RequestParam("file") @Nullable String filePath) {
        if(filePath!=null){
            filePath = filePath.replaceAll(" ","+");
        }
        ModelAndView mv = new ModelAndView("file-viewer");
        mv.addObject("fileContent", fileExplorerService.readSmallFile(filePath));
        return mv;
    }

    @Autowired
    public void setFileExplorerService(FileExplorerService fileExplorerService) {
        this.fileExplorerService = fileExplorerService;
    }
}
