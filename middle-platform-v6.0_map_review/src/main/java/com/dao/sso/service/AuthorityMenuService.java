package com.dao.sso.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.dao.common.exception.SsoException;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.response.AuthorityMenuDTO;
import com.dao.sso.dto.response.ExportAuthorityMenuJsonDTO;
import com.dao.sso.entity.AuthorityMenu;
import com.dao.sso.entity.AuthorityMenuResource;
import com.dao.sso.entity.Role;
import com.dao.sso.repository.AuthorityMenuRepository;
import com.dao.util.DateUtil;
import com.dao.util.PropertyUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author zhuyc
 * @description: app权限操作service
 * @date 2019-09-23 15:00
 */
@Service
public class AuthorityMenuService {

    @Autowired
    private AuthorityMenuRepository authorityMenuRepository;

    @Autowired
    private RoleService roleService;

    @Autowired
    private MongoTemplate template;

    /**
     * 保存权限菜单
     *
     * @param authorityMenu
     * @return
     */
    public ResultDTO saveAuthorityMenu(AuthorityMenu authorityMenu) {
        ResultDTO result = new ResultDTO();

        if (null == authorityMenu.getModelCode()) {
            //参数必填
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.PARAMETER_IS_REQUIRED));
            return result;
        }

        AuthorityMenu a = authorityMenuRepository.getAuthorityMenuByModelCode(authorityMenu.getModelCode());

        if (null != a) {
            //该appCode下已有权限菜单数据，进行修改操作
            return modifyAuthorityMenu(authorityMenu, a);
        }

        if (CollectionUtils.isEmpty(authorityMenu.getPermissions())) {
            //权限菜单为空
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.MENU_IS_NULL));
        } else {
            //递归判断key是否存在并且判断有无重复值
            HashSet<String> keySet = new HashSet<String>();

            if (judgeKeyCorrect(authorityMenu.getPermissions(), keySet)) {
                //权限菜单中key有空值或存在重复的key
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.MENU_KEY_IS_ERROR));
            } else {
                authorityMenuRepository.save(authorityMenu);
                result.setCode(StatusConstant.SUCCESS);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
            }
        }

        return result;
    }

    /**
     * 更新权限菜单
     *
     * @param authorityMenu 新权限菜单
     * @param a             旧权限菜单
     * @return
     */
    private ResultDTO modifyAuthorityMenu(AuthorityMenu authorityMenu, AuthorityMenu a) {
        ResultDTO result = new ResultDTO();

        if (null == authorityMenu.getModelCode()) {
            //参数必填
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.PARAMETER_IS_REQUIRED));
            return result;
        }

        if (CollectionUtils.isEmpty(authorityMenu.getPermissions())) {
            //权限菜单为空
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.MENU_IS_NULL));
        } else {
            //递归判断key是否存在并且判断有无重复值
            HashSet<String> keySet = new HashSet<String>();

            if (judgeKeyCorrect(authorityMenu.getPermissions(), keySet)) {
                //权限菜单中key有空值或存在重复的key
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.MENU_KEY_IS_ERROR));
            } else {
                HashSet<String> oldKeySet = new HashSet<String>();
                HashSet<String> newKeySet = new HashSet<String>();
                oldKeySet = getKeySet(a.getPermissions(), oldKeySet);
                newKeySet = getKeySet(authorityMenu.getPermissions(), newKeySet);

                a.setModelCode(authorityMenu.getModelCode());
                a.setPermissions(authorityMenu.getPermissions());
                a.setUpdatedByUser(UserThreadLocalManager.getUserName());
                a.setUpdateTime(LocalDateTime.now());
                authorityMenuRepository.save(a);

                //旧的key集合与新的key集合取差集
                oldKeySet.removeAll(newKeySet);

                //清除角色表中无效的权限菜单key
                if (!CollectionUtils.isEmpty(oldKeySet)) {
                    Criteria condition = new Criteria();
                    condition.and("authorityKeys").in(oldKeySet);
                    Query query = new Query(condition);
                    Update update = new Update();
                    update.set("timestampCode", DateUtil.getNowTimeStamp());
                    update.set("updatedByUser", UserThreadLocalManager.getUserName());
                    update.set("updateTime", LocalDateTime.now());
                    update.pullAll("authorityKeys", oldKeySet.toArray());
                    template.updateMulti(query, update, Role.class);
                }

                result.setCode(StatusConstant.SUCCESS);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
            }
        }

        return result;
    }

    /**
     * 获取权限菜单数据
     *
     * @param appCode
     * @return
     */
    public AuthorityMenu getAuthorityMenu(String appCode) {
        return authorityMenuRepository.getAuthorityMenuByModelCode(appCode);
    }

    /**
     * 权限菜单导出json文件
     *
     * @param response
     */
    public void exportAuthorityMenuJsonFile(HttpServletResponse response) {
        //封装权限菜单数据
        ExportAuthorityMenuJsonDTO jsonDTO = new ExportAuthorityMenuJsonDTO();
        jsonDTO.setAuthorityMenu(authorityMenuRepository.findAll().stream().map(AuthorityMenuDTO::convertToDTO).collect(Collectors.toList()));
        jsonDTO.setRole(roleService.getAll());

        OutputStream toClient = null;
        try {
            //设置响应格式
            response.setHeader("content-type", "application/octet-stream");
            response.setContentType("application/octet-stream");

            //下载文件能正常显示中文
            response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode("SSO-Role-Permission.json", "UTF-8"));
            response.addHeader("fileName", URLEncoder.encode("SSO-Role-Permission.json", "UTF-8"));

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            toClient = new BufferedOutputStream(response.getOutputStream());
            toClient.write(gson.toJson(jsonDTO).getBytes());
            toClient.flush();
        } catch (IOException e) {
            //权限菜单json数据导出失败
            e.printStackTrace();
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.MENU_DATA_EXPORT_ERROR) + e.getMessage());
        } finally {
            if (null != toClient) {
                try {
                    toClient.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * 递归判断key是否存在并且判断有无重复值
     *
     * @param list
     * @param hashSet
     */
    private boolean judgeKeyCorrect(List<AuthorityMenuResource> list, HashSet<String> hashSet) {
        for (AuthorityMenuResource resource : list) {
            if (StringUtils.isBlank(resource.getKey()) || !hashSet.add(resource.getKey())) {
                return true;
            }

            if (!CollectionUtils.isEmpty(resource.getChildren())) {
                if (judgeKeyCorrect(resource.getChildren(), hashSet)) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * 递归获取所有的key集合
     *
     * @param list
     * @param hashSet
     * @return
     */
    private HashSet<String> getKeySet(List<AuthorityMenuResource> list, HashSet<String> hashSet) {
        for (AuthorityMenuResource resource : list) {
            hashSet.add(resource.getKey());

            if (!CollectionUtils.isEmpty(resource.getChildren())) {
                getKeySet(resource.getChildren(), hashSet);
            }
        }

        return hashSet;
    }

    public List<AuthorityMenu> getAllAuthorityMenu() {
        return authorityMenuRepository.findAll();
    }
}
