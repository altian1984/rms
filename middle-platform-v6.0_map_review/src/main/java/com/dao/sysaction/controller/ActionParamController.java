package com.dao.sysaction.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.dto.base.vda5050.AdapterType;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.sysaction.service.ActionParamService;
import com.dao.util.AssertUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/dao/actionParam")
public class ActionParamController {
    @Autowired
    ActionParamService actionParamService;

    @GetMapping(value = "/getAllActionParam", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllActionParam(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<AdapterType, List<VehicleAction>> allActionParam = actionParamService.getAllActionParam(siteId,scene);
        return new ResponseEntity(allActionParam, HttpStatus.OK);
    }
}
