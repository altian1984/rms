package com.dao.translate;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.dto.PageResponseDTO;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.interceptor.PassToken;
import com.dao.translate.dto.*;
import com.dao.translate.entity.Translation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/11
 */

@Slf4j
@RestController
@RequestMapping("/dao/translation")
public class TranslationController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private I18nService i18nService;

    @RequestMapping(value = "/addOrUpdateTranslation", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity addOrUpdateTranslation(@RequestBody Translation translation) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {

            i18nService.addOrUpdateTranslation(translation);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "addOrUpdateTranslation,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/batchUpdateTranslation", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchUpdateTranslation(@RequestBody List<Translation> translations) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            i18nService.batchUpdateTranslation(translations);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "batchUpdateTranslation,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/importTranslation", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity importTranslation(@RequestBody BatchImportTranslationDTO batchImportTranslationDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            if(batchImportTranslationDTO.getMerge()){
                i18nService.batchMergeImportTranslation(batchImportTranslationDTO);
            }else{
                i18nService.batchImportTranslation(batchImportTranslationDTO);
            }
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "batchImportTranslation,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/batchImportTranslation", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchImportTranslation(@RequestBody BatchImportTranslationDTO batchImportTranslationDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            i18nService.batchImportTranslation(batchImportTranslationDTO);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "batchImportTranslation,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/batchMergeImportTranslation", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchMergeImportTranslation(@RequestBody BatchImportTranslationDTO batchImportTranslationDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            i18nService.batchMergeImportTranslation(batchImportTranslationDTO);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "batchMergeImportTranslation,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/deleteById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteById(@RequestParam String id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            i18nService.deleteById(id);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "deleteById,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/batchDeleteById", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchDeleteById(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            i18nService.batchDeleteById(ids);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "batchDeleteById,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/deleteByAppCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteByAppCode(@RequestParam String appCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            i18nService.deleteByAppCode(appCode);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "deleteByAppCode,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/deleteByAppCodeAndKey", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteByAppCodeAndKey(@RequestParam String appCode, @RequestParam String languageKey) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            i18nService.deleteByAppCodeAndKey(appCode, languageKey);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "deleteByAppCodeAndKey,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/getById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getById(@RequestParam String id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            Translation translation = i18nService.getById(id);
            return new ResponseEntity<>(translation, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getById,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/getAllTranslation", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllTranslation() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            List<Translation> translationList = i18nService.getAllTranslation();
            return new ResponseEntity<>(translationList, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getAllTranslation,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @PassToken
    @RequestMapping(value = "/getValueByAppCodeAndKeyAndLanguageType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getValueByAppCodeAndKeyAndLanguageType(@RequestParam String appCode, @RequestParam String languageKey, @RequestParam String languageType) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            KeyAndValueDTO value = i18nService.getValueByAppCodeAndKeyAndLanguageType(appCode, languageKey, languageType);
            return new ResponseEntity<>(value, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getValueByAppCodeAndKeyAndLanguageType,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据appC加载翻译,返回类型为Map<语言种类,Map<key,value>>
     *
     * @param appCode
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getTranslationByAppCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getTranslationByAppCode(String appCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            Map<String, List<Translation>> translationMap = i18nService.getTranslationsByAppCode(appCode);
            return new ResponseEntity<>(translationMap, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getValueByAppCodeAndKeyAndLanguageType,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @PassToken
    @RequestMapping(value = "/getBatchValueByAppCodeAndKeyAndLanguageType", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getBatchValueByAppCodeAndKeyAndLanguageType(@RequestBody BatchGetByKeysDTO keysDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            Map<String, String> values = i18nService.getBatchValueByAppCodeAndKeyAndLanguageType(keysDTO.getAppCode(), keysDTO.getLanguageKeys(), keysDTO.getLanguageType());
            return new ResponseEntity<>(values, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getValueByAppCodeAndKeyAndLanguageType,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @PassToken
    @RequestMapping(value = "/getTranslationByParam", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getTranslationByParam(@RequestBody TranslationParamDTO translationParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            List<TranslationDTO> translationDTOList = i18nService.getTranslationByParam(translationParamDTO);
            return new ResponseEntity<>(translationDTOList, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getTranslationByParam,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @RequestMapping(value = "/getTranslationByPage", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getTranslationByPage(@RequestBody TransaltionPageParamDTO pageParamDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        PageResponseDTO pageResponseDTO = i18nService.getTranslationByPage(pageParamDTO);
        try {
            return new ResponseEntity<>(pageResponseDTO, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getTranslationByPage,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @PassToken
    @RequestMapping(value = "/getValueFromI18nByLanguage", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getValueFromI18nByLanguage(@RequestParam String key, @RequestParam String languageType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String value = i18nService.getValueFromI18nByLanguage(key,languageType);
            return new ResponseEntity<>(value, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getTranslationByParam,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    @PassToken
    @RequestMapping(value = "/getAdapterTranslate", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResultDTO> getAdapterActionTranslate(@RequestParam String language){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            Map<String, String> translateValue = i18nService.getAdapterValueFromI18nByLanguage(siteId,language);
            ResultDTO resultDTO = new ResultDTO();
            resultDTO.setCode(ResultCode.SUCCESS.getCode());
            resultDTO.setMessage(ResultCode.SUCCESS.getDesc());
            resultDTO.setData(translateValue);
            return new ResponseEntity<>(resultDTO, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, "getTranslationByParam,错误信息{}", e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


//    @RequestMapping(value = "/initWithDefault", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity initWithDefault( String appCode) {
//        translationService.initWithDefault(appCode);
//        try {
//            return new ResponseEntity(HttpStatus.OK);
//        } catch (Exception e) {
//            i18nLogService.apiError(e,"initWithDefault,错误信息{}",e.getMessage());
//            throw new TranslaterException(ResultCode.FAILED.getCode(), e.getMessage());
//        }
//    }

}
