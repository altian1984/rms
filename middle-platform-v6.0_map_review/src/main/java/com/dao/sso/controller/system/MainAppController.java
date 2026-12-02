package com.dao.sso.controller.system;

import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.entity.MainApp;
import com.dao.sso.service.MainAppService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/07/20
 */

@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/mainApp")
public class MainAppController {

    @Autowired
    private MainAppService mainAppService;

    @PostMapping(value = "/add",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity add(@RequestBody MainApp mainApp){
        String id = mainAppService.addOrUpdate(mainApp);
        return new ResponseEntity(id,HttpStatus.OK);
    }

    @PostMapping(value = "/update",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity update(@RequestBody MainApp mainApp){
        String id = mainAppService.addOrUpdate(mainApp);
        return new ResponseEntity(id,HttpStatus.OK);
    }

    @GetMapping(value = "/deleteById/{id}",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity deleteById(@PathVariable("id") String id){
        mainAppService.deleteMainApp(id);
        return new ResponseEntity(HttpStatus.OK);
    }

    @PassToken
    @GetMapping(value = "/findAllMainApp",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity findAllMainApp(){
        List<MainApp> mainAppList = mainAppService.findAllMainApp();
        return new ResponseEntity(mainAppList,HttpStatus.OK);
    }

    /**
     * 查询系统访问地址
     * @return
     */
    @PassToken
    @GetMapping(value = "/findWebAddress",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public Map<String,String> findWebAddress(){
        List<MainApp> mainAppList = mainAppService.findAllMainApp();
        String address = "";
        Map<String,String> urlMap= new HashMap<>();
        if(!CollectionUtils.isEmpty(mainAppList)){
            address = mainAppList.get(0).getWebAddress();
        }
        urlMap.put("url",address);
        return urlMap;
    }

    @GetMapping(value = "/findById",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity findById(String id){
        MainApp mainApp = mainAppService.findById(id);
        return new ResponseEntity(mainApp,HttpStatus.OK);
    }

    @PassToken
    @GetMapping(value = "/findByWebAddress",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity findByWebAddress(String webAddress){
        MainApp mainApp = mainAppService.findByWebAddress(webAddress);
        return new ResponseEntity(mainApp,HttpStatus.OK);
    }

    @GetMapping(value = "/findLogoByWebAddress",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @PassToken
    public ResponseEntity findLogoByWebAddress(String webAddress){
        MainApp mainApp = mainAppService.findByWebAddress(webAddress);
        if(mainApp!=null){
            return new ResponseEntity(mainApp.getLogo(),HttpStatus.OK);
        }else{
            return null;
        }
    }

    @GetMapping(value = "/findLogo",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    @PassToken
    public Map<String,String> findLogo(String webAddress){
        MainApp mainApp = mainAppService.findByWebAddress(webAddress);
        Map<String,String> result = new HashMap<>();
        if(mainApp!=null){
            result.put("logo",mainApp.getLogo());
        }
        return result;
    }

    @PostMapping(value = "/saveAllMainApp",produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity saveAllMainApp(@RequestBody List<MainApp> mainAppList){
        try {
            mainAppService.saveAllMainApp(mainAppList);
            return new ResponseEntity(HttpStatus.OK);
        }catch (Exception e){
            return new ResponseEntity(HttpStatus.BAD_REQUEST);
        }

    }
}
