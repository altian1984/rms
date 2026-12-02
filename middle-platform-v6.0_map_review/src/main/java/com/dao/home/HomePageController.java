package com.dao.home;

import com.dao.common.log.RMSLogService;
import com.dao.interceptor.PassToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 首页配置
 */
@RestController
@Slf4j
@RequestMapping("dao/homePage")
public class HomePageController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private HomePageService homePageService;

    /**
     * 保存首页内容
     * @return
     */
    @PostMapping("/saveHomePage")
    public ResponseEntity saveHomePage(@RequestBody HomePage homePage){
        homePageService.saveHomePage(homePage);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询所有首页配置
     * @return
     */
    @PassToken
    @GetMapping("/findAllHomePage")
    public ResponseEntity<List<HomePage>> findAllHomePage(){
        return new ResponseEntity<>(homePageService.findAllHomePage(),HttpStatus.OK);
    }
}
