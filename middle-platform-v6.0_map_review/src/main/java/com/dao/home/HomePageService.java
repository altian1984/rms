package com.dao.home;

import com.dao.common.log.RMSLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class HomePageService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private HomePageRepository homePageRepository;

    public void saveHomePage(HomePage homePage){
        homePageRepository.save(homePage);
    }

    public List<HomePage> findAllHomePage(){
        return homePageRepository.findAll();
    }
}
