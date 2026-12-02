package com.dao.sso.controller.system;

import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserLoginToken;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.SystemTimeZoneDTO;
import com.dao.sso.entity.App;
import com.dao.sso.entity.Environment;
import com.dao.sso.entity.TimeZone;
import com.dao.sso.entity.User;
import com.dao.sso.service.EnvironmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author wangrifeng
 * @date 2019/08/01
 */

/**
 * 环境配置接口
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/environment")
public class EnvironmentController extends BaseController<App> {

    @Autowired
    private EnvironmentService environmentService;

    /**
     * 新增自定义环境并保存
     * @param environment
     * @return
     */
    @PostMapping(value = "/saveEnvironment", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String saveEnvironment(@RequestBody Environment environment){
        ResultDTO resultDTO=failedResult();
        if (environment!=null){
           resultDTO= environmentService.saveEnironment(environment);
        }
        return toJson(resultDTO);
    }

    /**
     * 根据id删除自定义环境
     * @param id
     * @return
     */
    @GetMapping(value = "/deleteEnvironment",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteEnvironment(String id){
        ResultDTO resultDTO=failedResult();
        if (!StringUtils.isEmpty(id)){
            resultDTO = environmentService.deleteEnironment(id);
        }
        return toJson(resultDTO);
    }

    /**
     * 获取所有的自定义环境
     * @return
     */
    @PassToken
    @GetMapping(value = "/getAllEnvironment",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getAllEnvironment(){
        List<Environment> environmentList = environmentService.getAllEnvironment();
        return toJson(environmentList);
    }

    /**
     * 更新自定义环境
     * @param environment
     * @return
     */
    @PostMapping(value = "/updateEnvironment", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateEnvironment(@RequestBody Environment environment){
        ResultDTO resultDTO = failedResult();
        if (environment!=null){
            resultDTO = environmentService.updateEnvironmen(environment);
        }
        return toJson(resultDTO);
    }

    /**
     * 修改自定义环境标记
     * @param appCode
     * @param id
     * @return
     */
    @GetMapping(value = "/updateEnvironmentFlag", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateEnvironmentFlag(String id, String appCode){
        User user = UserThreadLocalManager.getUser();
        ResultDTO resultDTO = environmentService.updateEnvFlag(id, user.getId(), appCode);
        return toJson(resultDTO);
    }

    /**
     * 获取所有的时区时间
     * @return
     */
    @GetMapping(value = "/getAllTimeZone", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<TimeZone> getAllTimeZone(){
        TimeZone timeZone = environmentService.getTimeZone();
        return new ResponseEntity<>(timeZone, HttpStatus.OK);
    }

    /**
     * 修改系统时区
     * @param systemTimeZoneDTO
     * @return
     */
    @PostMapping(value = "/setSystemTimeZone",  produces=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity setSystemTimeZone(@RequestBody SystemTimeZoneDTO systemTimeZoneDTO){
        environmentService.setSystemTimeZone(systemTimeZoneDTO.getTimeZone());
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取系统时区
     * @return
     */
    @RequestMapping(value = "/getSystemTimeZone", method = RequestMethod.GET,produces=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TimeZone> getSystemTimeZone(){
        TimeZone systemTimeZone = environmentService.getSystemTimeZone();
        return new ResponseEntity<>(systemTimeZone, HttpStatus.OK);
    }
}
