package com.dao.api;

import com.dao.api.entity.FastApi;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.entity.User;
import com.dao.task.entity.QuickTaskType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

@Service
public class FastApiService {

    @Autowired
    private FastApiRepository fastApiRepository;

    /**
     * 保存快捷接口
     * @param siteId
     * @param fastApi
     */
    public FastApi saveFastApi(Integer siteId, FastApi fastApi) {
        fastApi.setSiteId(siteId);
        String userName = UserThreadLocalManager.getUserName();
        fastApi.setCreatedByUser(userName);
        fastApi.setUpdatedByUser(userName);
        if (fastApi.getId() != null){
            fastApi.setUpdateTime(LocalDateTime.now());
        }
        return fastApiRepository.save(fastApi);
    }

    /**
     * 获取所有的快捷接口
     * @param siteId
     * @return
     */
    public List<FastApi> getAllFastApi(Integer siteId) {
        return fastApiRepository.findAllBySiteId(siteId);
    }

    /**
     * 根据id删除快捷接口
     * @param ids
     */
    public void deleteFastApiByIds(List<String> ids) {
        fastApiRepository.deleteByIdIn(ids);
    }

    /**
     * 添加收藏的快捷接口
     * @param ids
     * @param userName
     */
    public void addFavoriteFastTask(List<String> ids, String userName) {
        if (!CollectionUtils.isEmpty(ids)){
            List<FastApi> fastApiList = fastApiRepository.findAllByIdIn(ids);
            fastApiList.forEach(fastApi -> {
                List<String> favoriteUsers = fastApi.getFavoriteUsers();
                if (!CollectionUtils.isEmpty(favoriteUsers)){
                    favoriteUsers.add(userName);
                }else {
                    favoriteUsers = new ArrayList<>();
                    favoriteUsers.add(userName);
                    fastApi.setFavoriteUsers(favoriteUsers);
                }
            });
            fastApiRepository.saveAll(fastApiList);
        }
    }

    /**
     * 移除收藏
     * @param ids
     * @param userName
     */
    public void removeFavoriteFastTask(List<String> ids, String userName) {
        if (!CollectionUtils.isEmpty(ids) || !StringUtils.isEmpty(userName)){
            List<FastApi> fastApiList = fastApiRepository.findAllByIdIn(ids);
            fastApiList.forEach(fastApi -> {
                List<String> favoriteUsers = fastApi.getFavoriteUsers();
                favoriteUsers.remove(userName);
                fastApi.setIsFavorite(false);
            });
            fastApiRepository.saveAll(fastApiList);
        }
    }

    /**
     * 获取快捷任务列表
     * @param siteId
     * @param user
     * @return
     */
    public Map<QuickTaskType, List<FastApi>> getFastTaskList(Integer siteId, User user) {
        List<FastApi> fastApiList = fastApiRepository.findAllBySiteId(siteId);
        String userName = user.getUsername();
        String userId = user.getId();
        Map<QuickTaskType, List<FastApi>> resultMap = new NullSafeConcurrentMap<>();
        resultMap.put(QuickTaskType.ALL, fastApiList);
        List<FastApi> sharedFastApi = new ArrayList<>();
        List<FastApi> ownFastApi = new ArrayList<>();
        List<FastApi> favoriteList = new ArrayList<>();
        for (FastApi fastApi : fastApiList){
            List<String> sharedUsers = fastApi.getSharedUsers();
            List<String> favoriteUsers = fastApi.getFavoriteUsers();
            if ((!CollectionUtils.isEmpty(sharedUsers) && sharedUsers.contains(userId))
                    || (sharedUsers != null && sharedUsers.size() == 0 && fastApi.getIsShared())){
                fastApi.setIsShared(true);
                sharedFastApi.add(fastApi);
                if (!CollectionUtils.isEmpty(favoriteUsers) && !favoriteUsers.contains(userName)){
                    fastApi.setIsFavorite(false);
                }
            }

            if (userName.equals(fastApi.getCreatedByUser())){
                ownFastApi.add(fastApi);
            }

            if (!CollectionUtils.isEmpty(favoriteUsers) && favoriteUsers.contains(userName)){
                fastApi.setIsFavorite(true);
                favoriteList.add(fastApi);
            }
        }
        resultMap.put(QuickTaskType.OWN, ownFastApi);
        resultMap.put(QuickTaskType.SHARED, sharedFastApi);
        resultMap.put(QuickTaskType.FAVORITE, favoriteList);
        return resultMap;
    }
}
