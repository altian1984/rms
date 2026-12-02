package com.dao.sso.service;

import com.dao.sso.entity.UserSite;
import com.dao.sso.repository.UserSiteRepository;
import com.dao.util.Util;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-29 14:35
 */
@Service
public class UserSiteService {

    @Autowired
    private UserSiteRepository userSiteRepository;


    /**
     * 根据userId获取UserSite
     * @param userId
     * @return
     */
    public List<UserSite> getUserSiteByUserId(String userId){
        List<UserSite> userSites = userSiteRepository.getUserSiteByUserId(userId);
        return userSites;
    }

    /**
     * 根据userId获取UserSite
     * @param userId
     * @return
     */
    public UserSite getUserSites(String userId,Integer siteId){
        String id = Util.createId(siteId,userId);
        return userSiteRepository.findById(id).orElse(null);
    }

    /**
     * 根据siteId获取UserSite
     * @param siteId
     * @return
     */
    public List<UserSite> getUserSiteBySiteId(Integer siteId){
        List<UserSite> userSites = userSiteRepository.getUserSiteBySiteId(siteId);
        return userSites;
    }

    /**
     * 保存UserSite
     * @param userSite
     */
    public void saveUserSite(UserSite userSite){
        userSite.setId(Util.createId(userSite.getSiteId(),userSite.getUserId()));
        userSiteRepository.save(userSite);
    }

    /**
     * 根据id删除UserSite
     * @param id
     */
    public void deleteUserSiteById(String id){
        userSiteRepository.deleteById(id);
    }
}
