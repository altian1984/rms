package com.dao.sso.service;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.entity.MainApp;
import com.dao.sso.repository.MainAppRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/07/20
 */

@Service
public class MainAppService {

    @Autowired
    private MainAppRepository mainAppRepository;

    /**
     * 新增或修改
     *
     * @param mainApp
     */
    public String addOrUpdate(MainApp mainApp) {
        if (mainApp == null) {
            return null;
        }
        mainApp.setUpdateTime(LocalDateTime.now());
        mainApp.setUpdatedByUser(UserThreadLocalManager.getUserName());
        return mainAppRepository.save(mainApp).getId();
    }

    /**
     * 根据id删除
     *
     * @param id
     */
    public void deleteMainApp(String id) {
        if (StringUtils.isEmpty(id)) {
            return;
        }
        mainAppRepository.deleteById(id);
    }

    /**
     * 查询quanb
     *
     * @return
     */
    public List<MainApp> findAllMainApp() {
        List<MainApp> mainAppList = mainAppRepository.findAll();
        if (mainAppList == null) {
            mainAppList = new ArrayList<>(1);
        }
        return mainAppList;
    }

    /**
     * 根据id查询
     *
     * @param id
     * @return
     */
    public MainApp findById(String id) {
        if (StringUtils.isEmpty(id)) {
            return new MainApp();
        }
        MainApp mainApp = mainAppRepository.getById(id);
        if (mainApp == null) {
            mainApp = new MainApp();
        }
        return mainApp;
    }

    /**
     * 根据 webAdress查询
     *
     * @param webAddress
     * @return
     */
    public MainApp findByWebAddress(String webAddress){
        if (StringUtils.isEmpty(webAddress)) {
            return new MainApp();
        }
        return mainAppRepository.getByWebAddress(webAddress);
    }

    /**
     * 保存全部
     *
     * @param mainAppList
     */
    public void saveAllMainApp(List<MainApp> mainAppList) {
        /*if (CollectionUtils.isEmpty(mainAppList)) {
            mainAppRepository.deleteAll();//如果为空
            return;
        }*/
        mainAppRepository.deleteAll();
        for (MainApp mainApp : mainAppList) {
            mainApp.setUpdatedByUser(UserThreadLocalManager.getUserName());
            mainApp.setUpdateTime(LocalDateTime.now());
        }
        mainAppRepository.saveAll(mainAppList);
    }

    /**
     * 查询系统地址
     *
     * @return
     */
    public String findWebAddress() {
        List<MainApp> mainAppList = mainAppRepository.findAll();
        String address = "";
        if(!CollectionUtils.isEmpty(mainAppList)){
            address = mainAppList.get(0).getWebAddress();
        }
        return address;
    }

    /**
     * 查询系统logo
     *
     * @return
     */
    public String findLogo(String webAddress) {
        MainApp mainApp = mainAppRepository.getByWebAddress(webAddress);
        String logo = "";
        if (mainApp!=null) {
            logo = mainApp.getLogo();
        }
        return logo;
    }
}
