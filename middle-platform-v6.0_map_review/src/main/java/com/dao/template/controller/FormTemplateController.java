package com.dao.template.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.template.entity.FormTemplate;
import com.dao.template.entity.Tab;
import com.dao.template.service.FormTemplateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统参数
 */
@RestController
@Slf4j
@RequestMapping("/dao/formTemplate")
public class FormTemplateController {

    @Autowired
    private FormTemplateService formTemplateService;

    /**
     * 添加系统参数
     * @param tabs
     */
    @PostMapping("/addFormTemplate")
    public void addFormTemplate(@RequestBody List<Tab> tabs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        FormTemplate formTemplate = new FormTemplate();
        formTemplate.setSiteId(siteId);
        formTemplate.setVehicleType("All");
        formTemplate.setTabs(tabs);
        formTemplateService.saveFormTemplate(formTemplate);
    }

    /**
     * 更新系统参数
     * @param keyValue
     */
    @PostMapping("/updateFormTemplateValue")
    public void updateFormTemplateValue(@RequestBody Map<String,Object> keyValue){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        formTemplateService.updateTemplate(siteId,keyValue,"All");
    }

    /**
     * 获取系统参数
     * @param language
     * @return
     */
    @GetMapping("/getFormTemplate")
    public List<Tab> getFormTemplate(@RequestParam String language){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        FormTemplate formTemplate = formTemplateService.getFormTemplateByI18N(siteId,"All", language);
        return formTemplate.getUiTabs();
    }

    @GetMapping("/parameterButton/{key}")
    public void parameterButton(@PathVariable("key") String key){

    }

    /**
     * 获取参数
     * @param key
     * @return
     */
    @GetMapping("/getParameter/{key}")
    public Object getParameter(@PathVariable("key") String key){
        //FormTemplate formTemplate = formTemplateService.getCachedFormTemplateBysiteIdAndTemplateId(siteId);
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        Object value = formTemplateService.getParamValue(siteId,"All", key);
        return value;
    }

    /**
     * 重置系统参数
     * @param
     * @return
     */
    @PostMapping("/reset")
    public ResponseEntity reset(){
        //FormTemplate formTemplate = formTemplateService.getCachedFormTemplateBysiteIdAndTemplateId(siteId);
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        formTemplateService.deleteTemplateBySiteId(siteId);
        return new ResponseEntity(HttpStatus.OK);
    }

}
