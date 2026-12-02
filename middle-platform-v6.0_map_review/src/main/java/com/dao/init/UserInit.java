package com.dao.init;

import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.dao.common.exception.SsoException;
import com.dao.sso.constant.ConfigConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.sso.dto.response.AuthorityMenuDTO;
import com.dao.sso.dto.response.ExportAuthorityMenuJsonDTO;
import com.dao.sso.dto.response.RoleExportDTO;
import com.dao.sso.entity.*;
import com.dao.sso.repository.*;
import com.dao.util.DateUtil;
import com.dao.util.Util;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.PathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-27 14:21
 */
@Component
public class UserInit {

    @Autowired
    UserRepository userRepository;

    @Autowired
    AppRepository appRepository;

    @Autowired
    Environment environment;

    @Autowired
    AuthorityMenuRepository authorityMenuRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    SiteRepository siteRepository;

    @PostConstruct
    public void init() {
        createUser();
        createAndUpdateWCSApp();
        createAndUpdateToteWCSApp();
        createAuthorityMenuAndRole();
    }

    private void createUser() {
        User admin = userRepository.findByUsername("admin");
        if(admin == null){
            admin = new User();
            admin.setUsername("admin");
            admin.setPassword(Util.encryptPassword("ABCD1234"));
            admin.setCreateDate(DateUtil.format(new Date()));
            admin.setLanguage("zh-CN");
            admin.setLevel(3);
            admin.setAdminType(AdminType.ADMIN);
            admin.setUserType(UserType.USER);
            userRepository.save(admin);
        }
        //加载admin的时候创建一条site数据
        List<Site> siteList = siteRepository.findAll();
        if (CollectionUtils.isEmpty(siteList)){ //没有创建site，创建一条默认的site1
            Site site = new Site();
            site.setSiteId(1);
            site.setSiteName("site1");
            siteRepository.save(site);
        }
    }

    private void createAndUpdateWCSApp(){
        App app = appRepository.getAppByAppCode(AppCode.WCS);
        String url = environment.getProperty("wcs.url");
        if (app == null) {
            app = new App(AppCode.WCS, url);
        } else {
            app.setAppUrl(url);
        }
        appRepository.save(app);
    }

    private void createAndUpdateToteWCSApp(){
        App app = appRepository.getAppByAppCode(AppCode.ToteWCS);
        String url = environment.getProperty("url.tote_wcs");
        if (app == null){
            app = new App(AppCode.ToteWCS, url);
        }else {
            app.setAppUrl(url);
        }
        appRepository.save(app);
    }

    /**
     * 初始化权限菜单和角色
     */
    private void createAuthorityMenuAndRole() {
        List<AuthorityMenu> authorityMenuList = authorityMenuRepository.findAll();
        List<Role> roleList = roleRepository.findAll();

        //都有数据不进行初始化
        if (!CollectionUtils.isEmpty(authorityMenuList) && !CollectionUtils.isEmpty(roleList)) {
            return;
        }

        //读取配置文件数据
        InputStream inputStream = null;
        InputStreamReader reader = null;

        try {
            String path = System.getProperty("user.dir");
            path = path + ConfigConstant.AUTHORITY_MENU_CONFIG_PATH;

            File file = new File(path);
            if (!file.exists()) {
                return;
            }

            inputStream = new PathResource(path).getInputStream();
            reader = new InputStreamReader(inputStream);
            ExportAuthorityMenuJsonDTO dto = new GsonBuilder().create().fromJson(reader, new TypeToken<ExportAuthorityMenuJsonDTO>() {
            }.getType());

            if (null == dto) {
                return;
            }

            //判断数据库中是否有权限菜单数据，没有读取配置文件初始化
            if (CollectionUtils.isEmpty(authorityMenuList)) {
                if (!CollectionUtils.isEmpty(dto.getAuthorityMenu())) {
                    authorityMenuRepository.saveAll(dto.getAuthorityMenu().stream().map(AuthorityMenuDTO::convertToEntity).collect(Collectors.toList()));
                }
            }

            //判断数据库中是否有角色数据，没有读取配置文件初始化
            if (CollectionUtils.isEmpty(roleList)) {
                if (!CollectionUtils.isEmpty(dto.getRole())) {
                    roleRepository.saveAll(dto.getRole().stream().map(RoleExportDTO::convertToEntity).collect(Collectors.toList()));
                }
            }
        } catch (IOException e) {
            throw new SsoException(StatusConstant.FAILED, "获取权限菜单流异常");
        } catch (Exception e) {
            throw new SsoException(StatusConstant.FAILED, "读取权限菜单数据异常");
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                e.getMessage();
            }

            try {
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                e.getMessage();
            }
        }
    }
}
