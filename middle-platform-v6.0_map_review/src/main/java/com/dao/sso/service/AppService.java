package com.dao.sso.service;

import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.entity.App;
import com.dao.sso.entity.AppCode;
import com.dao.sso.repository.AppRepository;
import com.dao.util.PropertyUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@Service("AppService")
public class AppService {

    @Autowired
    private AppRepository appRepository;

    /**
     * 添加app
     *
     * @param app
     * @return
     */
    public ResultDTO addApp(App app) {
        ResultDTO result = new ResultDTO(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.FAILED));
        App codeApp = this.queryAppByAppCode(app.getAppCode());
        if (codeApp != null) {
            return result;
        }
        App a = appRepository.save(app);
        if (null != a) {
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        }
        return result;
    }

    /**
     * 修改app
     *
     * @param app
     * @return
     */
    public ResultDTO updateApp(App app) {
        ResultDTO result = new ResultDTO(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.FAILED));
        Optional<App> optional = appRepository.findById(app.getId());
        App a;
        if (optional.isPresent()) {
            a = optional.get();
        } else {
            return result;
        }
        oldAppTransitionNewApp(a, app);
        if (null != appRepository.save(a)) {
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        }
        return result;
    }

    /**
     * 删除app
     *
     * @param id
     * @return
     */
    public ResultDTO deleteApp(String id) {
        appRepository.deleteById(id);
        ResultDTO result = new ResultDTO(StatusConstant.SUCCESS, PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 查询app
     *
     * @return
     */
    public List<App> queryAppList() {
        List<App> apps = appRepository.findAll();
        return apps;
    }

    /**
     * 通过appCode查询app
     *
     * @return
     */
    public App queryAppByAppCode(AppCode appCode) {
        return appRepository.getAppByAppCode(appCode);
    }

    public void oldAppTransitionNewApp(App oldEApp, App newApp) {
        if (newApp.getAppName() != null) {
            oldEApp.setAppName(newApp.getAppName());
        }
        if (newApp.getDescription() != null) {
            oldEApp.setDescription(newApp.getDescription());
        }
        if (newApp.getAppCode() != null) {
            oldEApp.setAppCode(newApp.getAppCode());
        }
        if (newApp.getAdditionalInfos() != null) {
            oldEApp.setAdditionalInfos(newApp.getAdditionalInfos());
        }
        if (newApp.getAppUrl() != null) {
            oldEApp.setAppUrl(newApp.getAppUrl());
        }
    }

}
