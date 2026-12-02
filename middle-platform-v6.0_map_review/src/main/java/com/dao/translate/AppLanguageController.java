package com.dao.translate;


import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.translate.dto.AppLanguageDTO;
import com.dao.translate.entity.AppLanguage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/13
 */

@Slf4j
@RestController
@RequestMapping("/dao/translation/appLanguage")
public class AppLanguageController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private AppLanguageService appLanguageService;

    @RequestMapping(value = "/addOrUpdate", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity addOrUpdate(@RequestBody AppLanguage appLanguage) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            appLanguageService.addOrUpdate(appLanguage);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "addOrUpdateAppLanguage,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    @RequestMapping(value = "/batchImport", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchImport(@RequestBody List<AppLanguage> appLanguages) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            appLanguageService.batchImport(appLanguages);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "batchImportAppLanguage,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/deleteById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteById(String id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            appLanguageService.deleteById(id);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "deleteByIdAppLanguage,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/findAllDTO", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity findAllDTO() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            List<AppLanguageDTO> appLanguageDTOList = appLanguageService.findAllDTO();
            return new ResponseEntity(appLanguageDTOList, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "findAllDTOAppLanguage,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/findAll", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity finAll() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            List<AppLanguage> appLanguageList = appLanguageService.findAll();
            return new ResponseEntity(appLanguageList, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "findAllAppLanguage,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }
}
