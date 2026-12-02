package com.dao.sfe4j.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.sfe4j.service.FileExplorerService;
import com.dao.sfe4j.vo.FileTreeVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.ServletContext;
import java.io.File;

@Controller
@RequestMapping("/dao/log-explorer")
public class FileExplorerController {

    private ServletContext servletContext;
    private FileExplorerService fileExplorerService;

    @GetMapping("/file-explorer")
    public ModelAndView exec(@RequestParam("dir") @Nullable String dir) {



        ModelAndView mv = new ModelAndView("file-explorer");
        mv.addObject("ctx", servletContext.getContextPath());
        mv.addObject("apibase", servletContext.getContextPath()+"/dao/log-explorer");
        mv.addObject("meta", fileExplorerService.buildMetaInfo());
        mv.addObject("token", SiteIdThreadLocalManager.getToken());
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        mv.addObject("siteId", siteId);
        if(!StringUtils.isEmpty(dir) && !"/".endsWith(File.separator)){ //分隔符不是 /, 一般是windows下，将所有/改为 \
//            dir =dir.replaceAll("/",File.separator);
            dir =dir.replaceAll("/","\\\\");
        }

        FileTreeVO fileTreeVO = fileExplorerService.buildFileTree(siteId==null?"global":"site"+siteId.toString(),dir);
        if(fileTreeVO == null) return null;
        mv.addObject("fileTree", fileTreeVO);
        return mv;
    }

    @Autowired
    public void setServletContext(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    @Autowired
    public void setFileExplorerService(FileExplorerService fileExplorerService) {
        this.fileExplorerService = fileExplorerService;
    }
}
