package com.dao.sso.controller.system;


import com.dao.interceptor.UserLoginToken;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.entity.Menu;
import com.dao.sso.service.MenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/menu")
public class MenuController extends BaseController {

    @Autowired
    private MenuService menuService;

    /**
     * 添加菜单
     * @param menu
     * @return
     */
    @PostMapping(value = "/addMenu", produces= MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String addMenu(@RequestBody Menu menu){
        ResultDTO resultDTO = failedResult();
        if (null != menu){
            resultDTO = menuService.addMenu(menu);
        }
        return toJson(resultDTO);
    }

    /**
     * 修改菜单
     * @param menu
     * @return
     */
    @PostMapping(value = "/updateMenu", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateMenu(@RequestBody Menu menu){
        ResultDTO resultDTO = failedResult();
        if (null != menu){
            resultDTO = menuService.updateMenu(menu);
        }
        return toJson(resultDTO);
    }

    /**
     * 删除菜单
     * @param treeId
     * @return
     */
    @GetMapping(value = "/deleteMenu", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteMean(String treeId, String parentId){
        ResultDTO resultDTO = failedResult();
        if (!StringUtils.isEmpty(treeId)){
            resultDTO = menuService.deleteMenu(treeId, parentId);
        }
        return toJson(resultDTO);
    }

    /**
     * 查询所有菜单
     * @return
     */
    @GetMapping(value = "/queryMenuList", produces=MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryMenuList(){
        //QueryMenuListResponseDTO dto = new QueryMenuListResponseDTO();
        List<Menu> menus = menuService.queryMenuList();
        return toJson(menus);
    }

}
