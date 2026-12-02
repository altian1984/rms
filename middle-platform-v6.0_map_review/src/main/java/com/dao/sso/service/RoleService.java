package com.dao.sso.service;

import com.dao.common.SpringDataPageable;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.constant.ConfigConstant;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.RoleAuthorityDTO;
import com.dao.sso.dto.request.RoleRequestDTO;
import com.dao.sso.dto.response.RoleDTO;
import com.dao.sso.dto.response.RoleExportDTO;
import com.dao.sso.dto.response.RoleTimestampCodeDTO;
import com.dao.sso.dto.response.SsoRoleDTO;
import com.dao.sso.entity.*;
import com.dao.sso.repository.RoleRepository;
import com.dao.sso.repository.UserRoleRepository;
import com.dao.sso.repository.WarehouseRoleRepository;
import com.dao.util.DateUtil;
import com.dao.util.PropertyUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@Service("RoleService")
public class RoleService {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private WarehouseRoleRepository warehouseRoleRepository;

    @Autowired
    MongoTemplate template;

    /**
     * 添加角色
     *
     * @param role
     * @return
     */
    public ResultDTO addRole(Role role) {
        ResultDTO result = new ResultDTO();

        if (StringUtils.isBlank(role.getLabel()) || role.getLevel() == null) {
            //参数必填
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.PARAMETER_IS_REQUIRED));
            return result;
        }

        //查询是否存在相同的角色编码
        if (null == role.getId()) {
            User user = UserThreadLocalManager.getUser();
            if(user.getLevel().intValue() < 2 || user.getLevel().intValue() < role.getLevel().intValue()){
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
                return result;
            }
            role.setTimestampCode(DateUtil.getNowTimeStamp());
            roleRepository.save(role);
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        } else {
            //该系统下存在相同的角色编码
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.ROLE_CODE_IS_EXIST));
        }

        return result;
    }


    public ResultDTO exportRole(List<Role> roles) {
        ResultDTO result = new ResultDTO();
        result.setCode(StatusConstant.FAILED);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));

        if(CollectionUtils.isEmpty(roles)){
            return result;
        }

        for(Role role : roles){
            if (StringUtils.isBlank(role.getLabel()) || role.getLevel() == null) {
                //参数必填
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.PARAMETER_IS_REQUIRED));
                return result;
            }
            User user = UserThreadLocalManager.getUser();
            if(user.getLevel().intValue() < 2 || user.getLevel().intValue() < role.getLevel().intValue()){
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
                return result;
            }
            role.setTimestampCode(DateUtil.getNowTimeStamp());
            Role r = roleRepository.findRoleById(role.getId());
            if(r != null){
                role.setId(r.getId());
                role.setCreateTime(r.getCreateTime());
            }
            //查询是否存在相同的角色编码
            /*Role r = roleRepository.findByCodeAndAppCode(role.getCode(), role.getAppCode());
            if (null == r) {

            } else {
                //该系统下存在相同的角色编码
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.ROLE_CODE_IS_EXIST));
                return result;
            }*/
        }


        roleRepository.saveAll(roles);
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }
    /**
     * 修改角色
     *
     * @param role
     * @return
     */
    public ResultDTO modifyRole(Role role) {
        ResultDTO result = new ResultDTO();

        Role r = roleRepository.findRoleById(role.getId());
        if (null == r) {
            //该角色不存在
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.ROLE_NOT_EXIST));
            return result;
        }

        if (StringUtils.isBlank(role.getLabel()) || role.getLevel() == null) {
            //参数必填
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.PARAMETER_IS_REQUIRED));
            return result;
        }

        //查询是否存在相同的角色编码
        //Role existRole = roleRepository.findByIdNotAndAppCode(role.getId(), role.getAppCode());
//        if (null == existRole) {
//            User user = UserThreadLocalManager.getUser();
//            if(user.getLevel().intValue() < 2 || user.getLevel().intValue() < role.getLevel().intValue()){
//                result.setCode(StatusConstant.FAILED);
//                result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
//                return result;
//            }
//            r.setLabel(role.getLabel());
//            r.setDescription(role.getDescription());
//            r.setAppCode(role.getAppCode());
//            r.setUpdatedByUser(UserThreadLocalManager.getUserName());
//            r.setUpdateTime(LocalDateTime.now());
//            r.setLevel(role.getLevel());
//            roleRepository.save(r);
//            result.setCode(StatusConstant.SUCCESS);
//            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
//        } else {
//            //该系统下存在相同的角色编码
//            result.setCode(StatusConstant.FAILED);
//            result.setMessage(PropertyUtil.getMessage(MessageConstant.ROLE_CODE_IS_EXIST));
//        }

        User user = UserThreadLocalManager.getUser();
        if(user.getLevel().intValue() < 2 || user.getLevel().intValue() < role.getLevel().intValue()){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
            return result;
        }
        r.setLabel(role.getLabel());
        r.setDescription(role.getDescription());
        r.setAppCode(role.getAppCode());
        r.setUpdatedByUser(UserThreadLocalManager.getUserName());
        r.setUpdateTime(LocalDateTime.now());
        r.setLevel(role.getLevel());
        if(!CollectionUtils.isEmpty(role.getAuthorityKeys())){
            r.setAuthorityKeys(role.getAuthorityKeys());
        }
        roleRepository.save(r);
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 分页查询角色列表
     *
     * @return
     */
    public List<RoleDTO> getRoleListForPage(SpringDataPageable pageable, RoleRequestDTO roleRequestDTO) {
        User user = UserThreadLocalManager.getUser();
        Criteria criteria = new Criteria();
        Query query = new Query();
        //Sort sort = new Sort(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);
        Sort sort = Sort.by(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);
        query.with(sort);

        if (StringUtils.isNotBlank(roleRequestDTO.getCode())) {
            criteria.and("code").is(roleRequestDTO.getCode());
        }

        if (StringUtils.isNotBlank(roleRequestDTO.getAppCode())) {
            criteria.and("appCode").is(roleRequestDTO.getAppCode());
        }

        query.addCriteria(criteria);
        pageable.setSort(sort);
        //long count = template.count(query, Role.class);
        List<RoleDTO> list = template.find(query.with(pageable), Role.class)
                .stream().filter(role -> role.getLevel() != null && user.getLevel()>=role.getLevel())
                .map(RoleDTO::convertToDTO)
                .collect(Collectors.toList());

        //将集合与分页结果封装
        //Page<RoleDTO> pagelist = new PageImpl<RoleDTO>(list, pageable, count);
        return list;
    }

    /**
     * 获取角色
     *
     * @param id
     * @return
     */
    public Role getRole(String id) {
        return roleRepository.findRoleById(id);
    }

    /**
     * 获取所有角色
     *
     * @param appCode
     * @return
     */
    public List<RoleDTO> getAllRoleList(AppCode appCode) {
        User user = UserThreadLocalManager.getUser();
        List<Role> list = new ArrayList<Role>();
        //Sort sort = new Sort(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);
        Sort sort = Sort.by(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);

        if (null == appCode) {
            list = roleRepository.findAll(sort);
        } else {
            list = roleRepository.findAllByAppCodeOrderByUpdateTimeDesc(appCode);
        }

        List<RoleDTO> dtoList = list.stream().filter(role -> role.getLevel() != null && user.getLevel() >= role.getLevel())
                .map(RoleDTO::convertToDTO)
                .collect(Collectors.toList());

        return dtoList;
    }

    /**
     * 获取所有角色及授权菜单
     *
     * @return
     */
    public List<RoleExportDTO> getAll() {
        return roleRepository.findAll().stream().map(RoleExportDTO::convertToDTO).collect(Collectors.toList());
    }

    /**
     * 对角色授权
     *
     * @param roleAuthorityDTO
     * @return
     */
    public ResultDTO authMenu(RoleAuthorityDTO roleAuthorityDTO) {
        ResultDTO result = new ResultDTO();

        Role r = roleRepository.findRoleById(roleAuthorityDTO.getId());
        if (null == r) {
            //该角色不存在
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.ROLE_NOT_EXIST));
            return result;
        }

        r.setAuthorityKeys(roleAuthorityDTO.getAuthorityKeys());
        r.setTimestampCode(DateUtil.getNowTimeStamp());
        r.setUpdatedByUser(UserThreadLocalManager.getUserName());
        r.setUpdateTime(LocalDateTime.now());
        roleRepository.save(r);
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));

        return result;
    }

    /**
     * api调用获取所有角色信息
     *
     * @param appCode
     * @return
     */
    public List<SsoRoleDTO> getAllRoleListByApi(AppCode appCode) {
        List<Role> list = new ArrayList<Role>();
        //Sort sort = new Sort(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);
        Sort sort = Sort.by(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);
        if (null == appCode) {
            list = roleRepository.findAll(sort);
        } else {
            list = roleRepository.findAllByAppCodeOrderByUpdateTimeDesc(appCode);
        }

        List<SsoRoleDTO> dtoList = list.stream()
                .map(SsoRoleDTO::convertToDTO)
                .collect(Collectors.toList());

        return dtoList;
    }

    /**
     * api调用获取用户相关的角色信息
     *
     * @param userId
     * @param warehouseCode
     * @return
     */
    public List<RoleTimestampCodeDTO> getAllUserRoleCodeList(String userId, String warehouseCode) {
        List<String> roleList = new ArrayList<String>();

        if (StringUtils.isNotBlank(warehouseCode)) {
            WarehouseRole warehouseRole = warehouseRoleRepository.findByUserIdAndWarehouseCode(userId, warehouseCode);
            if (null != warehouseRole) {
                roleList = warehouseRole.getRoleIds();
            }
        } else {
            UserRole userRole = userRoleRepository.findUserRoleByUserId(userId);
            if (null != userRole) {
                roleList = userRole.getRoleIds();
            }
        }

        List<RoleTimestampCodeDTO> dtoList = roleRepository.findTimestampCodeListByIdIn(roleList).stream().map(RoleTimestampCodeDTO::convertToDTO).collect(Collectors.toList());

        return dtoList;
    }

    /**
     * 删除角色
     *
     * @param id
     * @return
     */
    public ResultDTO deleteRole(String id) {
        ResultDTO result = new ResultDTO();

        roleRepository.deleteById(id);

        //清除用户角色表和仓库角色表中相关的角色数据
        Criteria condition = new Criteria();
        condition.and("roleIds").is(id);
        Query query = new Query(condition);
        Update update = new Update();
        update.set("updatedByUser", UserThreadLocalManager.getUserName());
        update.set("updateTime", LocalDateTime.now());
        update.pull("roleIds", id);
        template.updateMulti(query, update, UserRole.class);
        template.updateMulti(query, update, WarehouseRole.class);

        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }
}