package com.dao.init;


import com.dao.mapf.CellTest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * @author altian
 * @description:
 * @date 2020/11/20
 */
@Order(9)
@Component
@Slf4j
public class MongoDataInit implements CommandLineRunner {


    @Autowired
    private SiteLockService siteLockService;

    @Override
    public void run(String... args) throws Exception {
        //启动抢锁
        new CellTest();
        siteLockService.startSiteLock();
    }


}
