package com.dao.sso.controller.system;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.SiteCloneDTO;
import com.dao.sso.dto.response.SiteNameDTO;
import com.dao.sso.entity.Site;
import com.dao.sso.service.SiteService;
import com.dao.util.AssertUtils;
import com.dao.util.PropertyUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @date 2019-01-28 15:33
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/site")
public class SiteController extends BaseController<Site> {

    @Autowired
    private SiteService siteService;

     /**
      * 添加site
      * @param site
      * @return
      */
     @PostMapping(value = "/addSite", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
     @PassToken
     public ResponseEntity<ResultDTO> addSite(@RequestBody Site site){
        ResultDTO result = failedResult();
        if (null != site){
            result = siteService.saveSite(site);
        }
        return new ResponseEntity<>(result, HttpStatus.OK);
     }

    /**
     * 修改site
     * @param site
     * @return
     */
    @PostMapping(value = "/updateSite", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<ResultDTO> updateSite(@RequestBody Site site){
        ResultDTO result = failedResult();
        if (null != site){
            result = siteService.updateSite(site);
        }
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     * 删除site
     * @param id
     * @return
     */
    @GetMapping(value = "/deleteSiteById", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteSiteById(String id){
        ResultDTO result = failedResult();
        if (!StringUtils.isEmpty(id)){
            result = siteService.deleteSiteById(id);

        }
        return toJson(result);
    }

    /**
     * 删除site
     * @param ids
     * @return
     */
    @GetMapping(value = "/deleteSiteByIds", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteSiteByIds(@RequestParam List<String> ids){
        if (!CollectionUtils.isEmpty(ids)){
            for(String id : ids){
                siteService.deleteSiteById(id);
            }
        }
        ResultDTO result = new ResultDTO();
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return toJson(result);
    }

    /**
     * 查询所有site
     * @return
     */
    @GetMapping(value = "/selectSiteList", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String selectSiteList(){
        List<Site> sites = siteService.querySiteList();
        return toJson(sites);
    }

    /**
     * 根据id查询site
     * @param siteId
     * @return
     */
     @GetMapping(value = "/querySiteById", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
     public String querySiteById(Integer siteId){
         ResultDTO result = failedResult();
         if (!StringUtils.isEmpty(siteId)){
             Site site = siteService.querySiteBySiteId(siteId);
             return toJson(site);
         }
         return toJson(result);
     }


    /**
     * 根据用户id查询site
     * @param userId
     * @return
     */
    @GetMapping(value = "/querySiteByUserId", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String querySiteByUserId(String userId){
        ResultDTO result = failedResult();
        if (!StringUtils.isEmpty(userId)){
            List<Site> sites = siteService.querySiteByUserId(userId);
            return toJson(sites);
        }
        return toJson(result);
    }

    /**
     * 查询全部区域的区域名
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryAllSiteName", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryAllSiteName(){
        Map<Integer, String> nameMap = new HashMap<>();
        List<Site> siteList = siteService.querySiteList();
        if (!CollectionUtils.isEmpty(siteList)){
            for (Site site : siteList) {
                nameMap.put(site.getSiteId(), site.getSiteName());
            }
        }

        return toJson(nameMap);
    }

    /**
     * 查询区域的区域名
     * @return
     */
    @PassToken
    @GetMapping(value = "/querySiteNameBySiteId", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public SiteNameDTO querySiteNameBySiteId(Integer siteId){
        Site site = siteService.querySiteBySiteId(siteId);
        if (site !=null){
            return new SiteNameDTO(site.getSiteId(), site.getSiteName());
        }
        return null;
    }

    /**
     * 查询区域的区域名
     * @return
     */
    @PostMapping(value = "/cloneSite", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public void cloneSite(@RequestBody SiteCloneDTO siteCloneDTO){
        siteService.cloneSite(siteCloneDTO);
    }
}
