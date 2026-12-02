package com.dao.translate;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.PassToken;
import com.dao.translate.entity.LanguageType;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/13
 */

@Slf4j
@RestController
@RequestMapping("/dao/translation/languageType")
public class LanguageTypeController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private LanguageTypeService languageTypeService;

    @Autowired
    private I18nService i18nService;

    @RequestMapping(value = "/addOrUpdate", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity addOrUpdate(@RequestBody LanguageType languageType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            languageTypeService.addOrUpdate(languageType);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "addOrUpdateLanguageType,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    @RequestMapping(value = "/batchImport", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchImport(@RequestBody List<LanguageType> languageTypeList) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            languageTypeService.batchImport(languageTypeList);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "batchImportLanguageType,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/deleteById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteById(String id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            languageTypeService.deleteById(id);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "deleteByIdLanguageType,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @PassToken
    @RequestMapping(value = "/findAll", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity findAll() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            List<LanguageType> languageTypeList = languageTypeService.findAll();
//            for (LanguageType languageType : languageTypeList){
//                languageType.setName(i18nService.getValueFromI18nByLanguage(MessageConstant.PLATFORM_SSO_USER_LANGUAGE + languageType.getCode(), languageType.getCode()));
//            }
            return new ResponseEntity(languageTypeList, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "findAllLanguageType,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据id删除新增的语种
     * @param type
     * @return
     */
    @RequestMapping(value = "/deleteSysLang", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteSysLang(@RequestParam String type){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            languageTypeService.deleteSysLangByCode(type);
            return new ResponseEntity(HttpStatus.OK);
        }catch(Exception e){
            rmsLogService.apiError(siteId, e, "删除语种出错,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }
}
