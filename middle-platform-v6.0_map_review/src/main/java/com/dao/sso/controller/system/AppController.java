package com.dao.sso.controller.system;

import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.entity.App;
import com.dao.sso.entity.AppCode;
import com.dao.sso.service.AppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/app")
public class AppController extends BaseController<App> {

    @Autowired
    private AppService appService;

    /**
     * 添加app
     * @param app
     * @return
     */
    @PostMapping(value = "/addApp", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String addApp(@RequestBody App app){
        ResultDTO resultDTO = failedResult();
        if (null != app){
            resultDTO = appService.addApp(app);
        }
        return toJson(resultDTO);
    }

    /**
     * 修改app
     * @param app
     * @return
     */
    @PostMapping(value = "/updateApp", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateApp(@RequestBody App app){
        ResultDTO resultDTO = failedResult();
        if (null != app){
            resultDTO = appService.updateApp(app);
        }
        return toJson(resultDTO);
    }

    /**
     * 删除app
     * @param id
     * @return
     */
    @GetMapping(value = "/deleteApp", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteApp(String id){
        ResultDTO resultDTO = failedResult();
        if (!StringUtils.isEmpty(id)){
            resultDTO = appService.deleteApp(id);
        }
        return toJson(resultDTO);
    }

    /**
     * 查询app
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryAppList", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryAppList(){
        List<App> apps = appService.queryAppList();
        return toJson(apps);
    }

    /**
     * 查询app
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryAppByAppCode", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryAppByAppCode(AppCode appCode){
        App app = appService.queryAppByAppCode(appCode);
        return toJson(app);
    }
}
