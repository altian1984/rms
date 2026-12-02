package com.dao.api;

import com.dao.api.entity.FastApi;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.entity.User;
import com.dao.task.entity.QuickTaskType;
import com.dao.util.AssertUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 快捷接口
 */
@RestController
@RequestMapping("/dao/fastApi")
public class FastApiController {

    @Autowired
    private FastApiService fastApiService;

    /**
     * 保存快捷接口
     * @param fastApi
     * @return
     */
    @PostMapping("/saveFastApi")
    public ResponseEntity<FastApi> saveFastApi(@RequestBody FastApi fastApi){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        FastApi result = fastApiService.saveFastApi(siteId, fastApi);
        return new ResponseEntity(result, HttpStatus.OK);
    }

    /**
     * 获取当前site的所有接口
     * @return
     */
    @GetMapping("/getAllFastApi")
    public ResponseEntity<List<FastApi>> getAllFastApi(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<FastApi> allFastApi = fastApiService.getAllFastApi(siteId);
        return new ResponseEntity(allFastApi, HttpStatus.OK);
    }

    /**
     * 根据id删除快捷接口
     * @param ids
     * @return
     */
    @PostMapping("/deleteFastApiByIds")
    public ResponseEntity deleteFastApiByIds(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        fastApiService.deleteFastApiByIds(ids);
        return new ResponseEntity(ids,HttpStatus.OK);
    }

    /**
     * 添加收藏的快捷接口
     * @return
     */
    @PostMapping("/addFavoriteFastTask")
    public ResponseEntity addFavoriteFastTask(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userName = UserThreadLocalManager.getUserName();
        fastApiService.addFavoriteFastTask(ids,userName);
        return new ResponseEntity(ids, HttpStatus.OK);
    }

    /**
     * 移除收藏
     * @param ids
     * @return
     */
    @PostMapping("/removeFavoriteFastApi")
    public ResponseEntity removeFavoriteFastApi(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userName = UserThreadLocalManager.getUserName();
        fastApiService.removeFavoriteFastTask(ids, userName);
        return new ResponseEntity(ids, HttpStatus.OK);
    }

    /**
     * 获取快捷任务列表
     * @return
     */
    @GetMapping("/getFastTaskList")
    public ResponseEntity<Map<QuickTaskType, List<FastApi>>> getFastTaskList(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        User user = UserThreadLocalManager.getUser();
        Map<QuickTaskType, List<FastApi>> fastTaskList = fastApiService.getFastTaskList(siteId, user);
        return new ResponseEntity<>(fastTaskList, HttpStatus.OK);
    }
}
