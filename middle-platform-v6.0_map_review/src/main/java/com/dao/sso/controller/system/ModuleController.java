package com.dao.sso.controller.system;

import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.entity.Module;
import com.dao.sso.service.ModuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/model")
public class ModuleController {

    @Autowired
    private ModuleService moduleService;

    @PassToken
    @GetMapping("/getAllModule")
    public List<Module> getAllModule(){
        return moduleService.getAllModule();
    }

    @PostMapping("saveAll")
    public void saveAll(@RequestBody List<Module> moduleList){
        moduleService.saveAll(moduleList);
    }

    @PostMapping("getAllByAppCode")
    public List<Module> getAllByAppCode(@RequestBody List<String> appCodeList){
        return moduleService.getAllByAppCode(appCodeList);
    }

}
