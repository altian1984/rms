package com.dao.sso.controller.authority;

import com.dao.common.exception.SsoException;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.constant.StatusConstant;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.response.AuthorityMenuDTO;
import com.dao.sso.entity.AuthorityMenu;
import com.dao.sso.service.AuthorityMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;

/**
 * @author zhuyc
 * @description: app权限操作controller
 * @date 2019-09-23 15:00
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/authorityMenu")
public class AuthorityMenuController extends BaseController {

    @Autowired
    private AuthorityMenuService authorityMenuService;

    /**
     * 保存权限菜单
     *
     * @param authorityMenu
     * @return
     */
    @PostMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String saveAuthorityMenu(@RequestBody AuthorityMenu authorityMenu) {
        ResultDTO resultDTO = failedResult();

        if (null != authorityMenu) {
            resultDTO = authorityMenuService.saveAuthorityMenu(authorityMenu);
        }

        return toJson(resultDTO);
    }

    /**
     * 查询所有权限菜单
     *
     * @param appCode
     * @return
     */
    @GetMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getAuthorityMenu(String appCode) {
        ResultDTO resultDTO = failedResult();

        if (null != appCode) {
            AuthorityMenu authorityMenu = authorityMenuService.getAuthorityMenu(appCode);
            if (null != authorityMenu) {
                return toJson(AuthorityMenuDTO.convertToDTO(authorityMenu));
            } else {
                authorityMenu = new AuthorityMenu();
                authorityMenu.setModelCode(appCode);
                return toJson(AuthorityMenuDTO.convertToDTO(authorityMenu));
            }
        }

        return toJson(resultDTO);
    }

    /**
     * 查询所有权限菜单
     *
     * @param
     * @return
     */
    @GetMapping(value = "getAllAuthorityMenu", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getAllAuthorityMenu() {
        ResultDTO resultDTO = failedResult();
        List<AuthorityMenu> authorityMenu = authorityMenuService.getAllAuthorityMenu();
        if (null != authorityMenu) {
            return toJson(authorityMenu);
        } else {
            return toJson(new ArrayList());
        }
    }

    /**
     * 权限菜单导出json文件
     *
     * @param response
     */
    @PostMapping(value = "/export", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity exportAuthorityMenuJsonFile(HttpServletResponse response) {
        try {
            authorityMenuService.exportAuthorityMenuJsonFile(response);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            e.getMessage();
            throw new SsoException(StatusConstant.FAILED, e.getMessage());
        }
    }
}
