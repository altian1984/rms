package com.dao.sso.service;

import com.dao.sso.dto.response.UserWarehouseDTO;
import com.dao.sso.dto.response.WarehouseRoleDTO;
import com.dao.sso.dto.response.WarehouseStatusDTO;
import com.dao.sso.entity.Role;
import com.dao.sso.entity.WarehouseRole;
import com.dao.sso.repository.RoleRepository;
import com.dao.sso.repository.WarehouseRepository;
import com.dao.sso.repository.WarehouseRoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author zhuyc
 * @description: 仓库操作service
 * @date 2019-09-29 15:00
 */
@Service
public class WarehouseRoleService {

    @Autowired
    private WarehouseRoleRepository warehouseRoleRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private RoleRepository roleRepository;

    /**
     * 获取用户仓库列表
     *
     * @param userId
     * @return
     */
    public UserWarehouseDTO getWarehouseList(String userId) {
        UserWarehouseDTO userWarehouseDTO = new UserWarehouseDTO();

        List<WarehouseStatusDTO> warehouseList = warehouseRepository.findAll()
                .stream()
                .map(WarehouseStatusDTO::convertToDTO)
                .collect(Collectors.toList());

        List<String> warehouseCodeList = warehouseRoleRepository.findAllByUserId(userId)
                .stream()
                .filter(warehouseRole -> !CollectionUtils.isEmpty(warehouseRole.getRoleIds()))
                .map(WarehouseRole::getWarehouseCode)
                .collect(Collectors.toList());

        for (WarehouseStatusDTO dto : warehouseList
        ) {
            if (warehouseCodeList.contains(dto.getCode())) {
                dto.setFlag(true);
            }
        }

        userWarehouseDTO.setUserId(userId);
        userWarehouseDTO.setWarehouseList(warehouseList);
        return userWarehouseDTO;
    }

    /**
     * 获取用户仓库角色列表
     *
     * @param userId
     * @param warehouseCode
     * @return
     */
    public WarehouseRoleDTO getWarehouseRoleList(String userId, String warehouseCode) {
        WarehouseRoleDTO warehouseRoleDTO = new WarehouseRoleDTO();

        WarehouseRole warehouseRole = warehouseRoleRepository.findByUserIdAndWarehouseCode(userId, warehouseCode);

        warehouseRoleDTO.setUserId(userId);
        warehouseRoleDTO.setWarehouseCode(warehouseCode);

        if (null != warehouseRole) {
            warehouseRoleDTO.setRoleIds(warehouseRole.getRoleIds());
        }

        return warehouseRoleDTO;
    }

    /**
     * 添加仓库角色
     *
     * @param warehouseRole
     */
    public void addWarehouseRole(WarehouseRole warehouseRole) {
        warehouseRoleRepository.save(warehouseRole);
    }

    /**
     * 删除仓库角色
     *
     * @param userId
     * @param warehouseCode
     */
    public void deleteAllByUserIdAndWarehouseCode(String userId, String warehouseCode) {
        warehouseRoleRepository.deleteAllByUserIdAndWarehouseCode(userId, warehouseCode);
    }

    /**
     * 删除跟用户相关的仓库角色
     *
     * @param userId
     */
    public void deleteAllByUserId(String userId) {
        warehouseRoleRepository.deleteAllByUserId(userId);
    }

    /**
     * 根据用户id、仓库编码获取权限key
     *
     * @param userId
     * @return
     */
    public Set<String> getAuthorityKeys(String userId, String warehouseCode) {
        WarehouseRole warehouseRole = warehouseRoleRepository.findByUserIdAndWarehouseCode(userId, warehouseCode);
        Set<String> authorityKeys = new HashSet<String>();

        if (null != warehouseRole && !CollectionUtils.isEmpty(warehouseRole.getRoleIds())) {
            List<Role> roleList = roleRepository.findAllByIdIn(warehouseRole.getRoleIds());

            for (Role role : roleList
            ) {
                if (!CollectionUtils.isEmpty(role.getAuthorityKeys())) {
                    authorityKeys.addAll(role.getAuthorityKeys());
                }
            }
        }

        return authorityKeys;
    }
}
