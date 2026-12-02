package com.dao.sso.service;

import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.entity.Menu;
import com.dao.sso.repository.MenuRepository;
import com.dao.util.PrimaryKeyUtil;
import com.dao.util.PropertyUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@Service("MenuService")
public class MenuService {

    @Autowired
    private MenuRepository menuRepository;

    /**
     * 添加菜单
     * @param menu
     * @return
     */
    public ResultDTO addMenu(Menu menu){
        menu.setTreeId(PrimaryKeyUtil.generateId());
        menu.setChildren(new ArrayList<>());
        ResultDTO result = new ResultDTO();
        List<Menu> menus = menuRepository.findAll();
        if (CollectionUtils.isEmpty(menus)){
            menus.add(menu);
        }else if (!CollectionUtils.isEmpty(menus) && "0".equals(menu.getParentId())){
            menus.add(menu);
            getSortChildren(menus);
        }else {
            for (Menu m : menus) {//循环根节点
                addBuild(m, menu);
            }
        }
        menuRepository.deleteAll();
        menuRepository.saveAll(menus);
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 修改菜单
     * @param menu
     * @return
     */
    public ResultDTO updateMenu(Menu menu){
        ResultDTO result = new ResultDTO();
        List<Menu> menus = menuRepository.findAll();
        if (CollectionUtils.isEmpty(menus)){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
            return result;
        }else if ("0".equals(menu.getParentId())){
            for (Menu m : menus){
                if (m.getTreeId().equals(menu.getTreeId())){
                    m.setIcon(menu.getIcon());
                    m.setKey(menu.getKey());
                    m.setName(menu.getName());
                    m.setSortId(menu.getSortId());
                }
            }
            getSortChildren(menus);
        }else {
            for (Menu m : menus){
                updateBuild(m, menu);//循环根节点
            }
        }
        menuRepository.deleteAll();
        menuRepository.saveAll(menus);
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 删除菜单
     * @param treeId
     * @return
     */
    public ResultDTO deleteMenu(String treeId, String parentId){
        ResultDTO result = new ResultDTO();
        List<Menu> menus = menuRepository.findAll();
        if (CollectionUtils.isEmpty(menus)){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
            return result;
        }else if ("0".equals(parentId)){
            for (Menu m : menus){
                if (m.getTreeId().equals(treeId)){
                    menus.remove(m);
                    break;
                }
            }
            getSortChildren(menus);
        }else {
            for (Menu m : menus){
                deleteBuild(m, treeId, parentId);//循环根节点
            }
        }
        menuRepository.deleteAll();
        menuRepository.saveAll(menus);
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 查询所有菜单
     * @return
     */
    public List<Menu> queryMenuList(){
        List<Menu> menus = menuRepository.findAll();
        return menus;
    }


    /**
     * 添加字节点递归构造
     * @param me
     * @param menu
     */
    private void addBuild(Menu me, Menu menu){
        if (me.getTreeId().equals(menu.getParentId())){//找到上一级节点
            //添加菜单
            me.getChildren().add(menu);
            //子节点排序
            getSortChildren(me.getChildren());
        }else {
            if (!CollectionUtils.isEmpty(me.getChildren())){
                for (Menu men : me.getChildren()){
                    addBuild(men,menu);//递归
                }
            }
        }
    }

    /**
     * 修改字节点递归构造
     * @param me
     * @param menu
     */
    private void updateBuild(Menu me, Menu menu){
        if (me.getTreeId().equals(menu.getParentId())) {//找到上一级节点
            for (Menu m :me.getChildren()){
                if (m.getTreeId().equals(menu.getTreeId())){
                    m.setIcon(menu.getIcon());
                    m.setKey(menu.getKey());
                    m.setName(menu.getName());
                    m.setSortId(menu.getSortId());
                }
            }
            //子节点排序
            getSortChildren(me.getChildren());
        }else {
            if (!CollectionUtils.isEmpty(me.getChildren())) {
                for (Menu men : me.getChildren()){
                    updateBuild(men, menu);//递归
                }
            }
        }
    }


    /**
     * 删除字节点递归构造
     * @param me
     * @param treeId
     * @param parentId
     */
    private void deleteBuild(Menu me, String treeId, String parentId){
        if (me.getTreeId().equals(parentId) ) {//找到上一级节点
            List<Menu> menus = me.getChildren();
            for (Menu m : menus){
                if (m.getTreeId().equals(treeId)){
                    menus.remove(m);
                    break;
                }
            }
            //子节点排序
            getSortChildren(menus);
        }else {
            if (!CollectionUtils.isEmpty(me.getChildren())) {
                for (Menu men : me.getChildren()){
                    deleteBuild(men, treeId, parentId);//递归
                }
            }
        }
    }

    /**
     * 子节点排序
     * @param Means
     * @return
     */
    private List<Menu> getSortChildren(List<Menu> Means){
        Collections.sort(Means, new Comparator<Menu>() {
            @Override
            public int compare(Menu o1, Menu o2) {
                if (o1.getSortId() < o2.getSortId()){
                    return -1;
                }else {
                    return 1;
                }
            }
        }) ;
        return Means;
    }


}
