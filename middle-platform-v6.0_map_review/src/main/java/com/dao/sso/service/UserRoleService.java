package com.dao.sso.service;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.dto.response.RoleDTO;
import com.dao.sso.dto.response.UserRoleResponseDTO;
import com.dao.sso.entity.AppCode;
import com.dao.sso.entity.Role;
import com.dao.sso.entity.User;
import com.dao.sso.entity.UserRole;
import com.dao.sso.repository.RoleRepository;
import com.dao.sso.repository.UserRepository;
import com.dao.sso.repository.UserRoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author zhuyc
 * @description: 用户角色操作service
 * @date 2019-09-25 15:00
 */
@Service
public class UserRoleService {

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * 获取用户角色列表
     *
     * @param userId
     * @return
     */
    public UserRoleResponseDTO getUserRoleList(String userId) {
        UserRoleResponseDTO dto = new UserRoleResponseDTO();
        dto.setUserId(userId);

        UserRole userRole = userRoleRepository.findUserRoleByUserId(userId);
        User user = userRepository.findUserById(userId);
        User loginUser = UserThreadLocalManager.getUser();
        if(loginUser.getLevel() == null || user.getLevel() > loginUser.getLevel()){
            return null;
        }
        if (null != userRole) {
            List<RoleDTO> roleDTO = roleRepository.findAllByIdIn(userRole.getRoleIds())
                    .stream().filter(role -> role.getLevel()!=null)
                    .map(RoleDTO::convertToDTO)
                    .collect(Collectors.toList());

            dto.setRoles(roleDTO);
        }

        return dto;
    }

    /**
     * 获取全部用户角色列表
     *
     * @return
     */
    public List<UserRole> getUserRoleList() {
            return userRoleRepository.findAll();
    }



    /**
     * 检查用户是否具有appCode的角色
     *
     * @param userId
     * @return
     */
    public Boolean checkUserHasRoleByAppCode(String userId, AppCode appCode) {
        UserRole userRole = userRoleRepository.findUserRoleByUserId(userId);

        if (null != userRole) {
            List<Role> roleList;
//            if (StringUtils.isNotEmpty(code)){
//                roleList = roleRepository.findAllByIdInAndAppCodeAndCode(userRole.getRoleIds(),appCode);
//            }else {
//                roleList = roleRepository.findAllByIdInAndAppCode(userRole.getRoleIds(),appCode);
//            }
            roleList = roleRepository.findAllByIdInAndAppCode(userRole.getRoleIds(),appCode);

            if (!CollectionUtils.isEmpty(roleList)){
                return true;
            }
        }

        return false;
    }

    /**
     * 删除用户角色
     *
     * @param userId
     */
    public void deleteAllByUserId(String userId) {
        userRoleRepository.deleteAllByUserId(userId);
    }

    /**
     * 添加用户角色
     *
     * @param userRole
     */
    public void addUserRole(UserRole userRole,User user) {
        List<Role> roles = roleRepository.findAllByIdIn(userRole.getRoleIds());
//        List<String> roleIds = roles.stream().filter(role -> role.getLevel() != null && user.getLevel() != null && role.getLevel() <= user.getLevel()).map(Role::getId).collect(Collectors.toList());
        List<String> roleIds = roles.stream().filter(role -> role.getLevel() != null && user.getLevel() != null).map(Role::getId).collect(Collectors.toList());
        userRole.setRoleIds(roleIds);
        userRoleRepository.save(userRole);
    }

    /**
     * 根据用户id获取权限key
     *
     * @param userId
     * @return
     */
    public Set<String> getAuthorityKeys(String userId) {
        UserRole userRole = userRoleRepository.findUserRoleByUserId(userId);

        Set<String> authorityKeys = new HashSet<String>();

        if (null != userRole && !CollectionUtils.isEmpty(userRole.getRoleIds())) {
            List<Role> roleList = roleRepository.findAllByIdIn(userRole.getRoleIds());
            if(roleList.size()>0){
                for (int i = 0; i < roleList.size(); i++) {
                    Role role=roleList.get(i);
                    if (!CollectionUtils.isEmpty(role.getAuthorityKeys())) {
                        authorityKeys.addAll(roleList.get(i).getAuthorityKeys());
                    }

                }
            }

        }
        return authorityKeys;
    }
}
