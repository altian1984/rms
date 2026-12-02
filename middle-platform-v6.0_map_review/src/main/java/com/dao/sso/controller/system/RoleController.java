package com.dao.sso.controller.system;

import com.dao.common.SpringDataPageable;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.RoleAuthorityDTO;
import com.dao.sso.dto.request.RoleRequestDTO;
import com.dao.sso.dto.response.RoleDTO;
import com.dao.sso.entity.AppCode;
import com.dao.sso.entity.Role;
import com.dao.sso.service.RoleService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/role")
public class RoleController extends BaseController {

    @Autowired
    private RoleService roleService;

    /**
     * 添加角色
     *
     * @param role
     * @return
     */
    @PostMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String addRole(@RequestBody Role role) {
        ResultDTO resultDTO = failedResult();

        if (null != role) {
            resultDTO = roleService.addRole(role);
        }

        return toJson(resultDTO);
    }


    /**
     * 添加角色
     *
     * @param role
     * @return
     */
    @RequestMapping(value = "/exportRoles", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public String exportRoles(@RequestBody List<Role> role) {
        ResultDTO resultDTO = failedResult();

        if (null != role) {
            resultDTO = roleService.exportRole(role);
        }

        return toJson(resultDTO);
    }

    /**
     * 修改角色
     *
     * @param role
     * @return
     */
    @PutMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateRole(@RequestBody Role role) {
        ResultDTO resultDTO = failedResult();

        if (null != role) {
            resultDTO = roleService.modifyRole(role);
        }

        return toJson(resultDTO);
    }

    /**
     * 分页查询角色列表
     *
     * @param roleRequestDTO
     * @return
     */
    @GetMapping(value = "/pageList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getRoleListForPage(RoleRequestDTO roleRequestDTO) {
        ResultDTO result = failedResult();
        //PageResponseDTO<RoleDTO> pageResponseDTO = null;
        SpringDataPageable pageable = getPageable();
        if (null != roleRequestDTO) {
            List<RoleDTO> page = roleService.getRoleListForPage(pageable, roleRequestDTO);
            //pageResponseDTO = getPageObject(pageable, page);
            return toJson(page);
        }
        return toJson(result);
    }

    /**
     * 获取授权的菜单key
     *
     * @param id
     * @return
     */
    @GetMapping(value = "/authorityKeys", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getAuthorityKeyList(String id) {
        ResultDTO result = failedResult();
        if (StringUtils.isNotBlank(id)) {
            Role r = roleService.getRole(id);
            if (null != r) {
                RoleAuthorityDTO roleAuthorityDTO = new RoleAuthorityDTO();
                roleAuthorityDTO.setId(id);

                if (CollectionUtils.isEmpty(r.getAuthorityKeys())) {
                    roleAuthorityDTO.setAuthorityKeys(new ArrayList<String>());
                } else {
                    roleAuthorityDTO.setAuthorityKeys(r.getAuthorityKeys());
                }

                return toJson(roleAuthorityDTO);
            }
        }

        return toJson(result);
    }

    /**
     * 获取所有角色
     *
     * @param appCode
     * @return
     */
    @GetMapping(value = "/list", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getAllRoleList(AppCode appCode) {
        return toJson(roleService.getAllRoleList(appCode));
    }

    /**
     * 对角色授权
     *
     * @param roleAuthorityDTO
     * @return
     */
    @PutMapping(value = "/authority", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String authMenu(@RequestBody RoleAuthorityDTO roleAuthorityDTO) {
        ResultDTO resultDTO = failedResult();

        if (null != roleAuthorityDTO) {
            resultDTO = roleService.authMenu(roleAuthorityDTO);
        }

        return toJson(resultDTO);
    }

    /**
     * 删除角色
     *
     * @param id
     * @return
     */
    @DeleteMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteRole(String id) {
        ResultDTO resultDTO = failedResult();
        if (StringUtils.isNotBlank(id)) {
            resultDTO = roleService.deleteRole(id);
        }
        return toJson(resultDTO);
    }
}
