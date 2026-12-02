package com.dao.program;

import javax.script.ScriptException;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.translate.MessageConstant;
import com.dao.util.AssertUtils;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 页面js编程
 *
 */
@RestController
@Slf4j
@RequestMapping("/dao/program")
public class NashornController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private NashornService nashornService;

    @GetMapping("/runjs")
    public String runJsScript() {
        try {
            nashornService.runScript();
            return "Script executed successfully!";
        } catch (ScriptException e) {
            return "Error executing script: " + e.getMessage();
        }
    }

    @GetMapping("/getParamsAndMethods")
    public ResponseEntity<ParamAndMethodDTO> getParamsAndMethods(@RequestParam String functionName) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            ParamAndMethodDTO variable = null;
            NashornParamsAndMethodService nashornParamsAndMethodService = SpringUtil.getBeanByName(Constant.PROGRAM_NASHORN+functionName,NashornParamsAndMethodService.class);
            if (null != nashornParamsAndMethodService) {
                variable = nashornParamsAndMethodService.getParamAndMethod();
            } else {
                rmsLogService.error(siteId, "未获取到PROGRAM_NASHORN实现类:{}", Constant.PROGRAM_NASHORN+functionName);
            }
            return new ResponseEntity<>(variable, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "获取编程参数和方法失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }
}