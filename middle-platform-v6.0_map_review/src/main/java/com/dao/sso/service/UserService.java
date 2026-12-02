package com.dao.sso.service;

import com.dao.certificate.CertificateInfo;
import com.dao.certificate.service.SystemInfoService;
import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.common.SpringDataPageable;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.UserRequestDTO;
import com.dao.sso.dto.request.UserRoleDTO;
import com.dao.sso.dto.response.UserRoleResponseDTO;
import com.dao.sso.dto.response.UserWarehouseDTO;
import com.dao.sso.dto.response.WarehouseRoleDTO;
import com.dao.sso.entity.*;
import com.dao.sso.repository.*;
import com.dao.task.QuickTaskRepository;
import com.dao.translate.I18nService;
import com.dao.util.DateUtil;
import com.dao.util.PropertyUtil;
import com.dao.util.Util;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@Service("UserService")
public class UserService {

    @Autowired
    UserRepository userRepository;

    @Autowired
    MongoTemplate template;

    @Autowired
    UserSiteService userSiteService;

    @Autowired
    UserRoleService userRoleService;

    @Autowired
    WarehouseRoleService warehouseRoleService;

    @Autowired
    WarehouseRepository warehouseRepository;

    @Autowired
    TokenService tokenService;

    @Autowired
    SystemInfoService systemInfoService;

    @Autowired
    SiteService siteService;

    @Autowired
    UserRoleRepository userRoleRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    QuickTaskRepository quickTaskRepository;

    @Autowired
    I18nService i18nService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    SiteRepository siteRepository;

    /**
     * 根据用户名查询用户
     *
     * @param username
     * @return
     */
    public User findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    /**
     * 根据userId查询用户
     *
     * @param userId
     * @return
     */
    public User findUserById(String userId) {
        return userRepository.findUserById(userId);
    }

    /**
     * 添加用户
     *
     * @param user
     * @return
     */
    public ResultDTO saveUser(User user, String appId) {
        ResultDTO result = new ResultDTO();
        User nowUser = UserThreadLocalManager.getUser();
        if(user.getAdminType() != null && user.getLevel() == null){
            if(user.getAdminType().equals(AdminType.SUPERMANAGER)){
                user.setLevel(2);

            }else if(user.getAdminType().equals(AdminType.MANAGER)){
                user.setLevel(1);
            }else if(user.getAdminType().equals(AdminType.USER)){
                user.setLevel(0);
            }
            if(user.getUserType() == null){
                user.setUserType(UserType.USER);
            }
        }
        LimitValidationDTO message = null;
        try {
            CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
            message = systemInfoService.checkAdminType(user.getLevel(), systemInfoDTO);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if(message != null && !message.isValid()){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(message.getMessage());
            return result;
        }
        if(nowUser.getAdminType() != null && user.getLevel() != null
                && nowUser.getLevel().intValue() < user.getLevel().intValue()){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.CAN_NOT_CREATE_LEVEL_USER));
            return result;
        }
        if(nowUser.getAdminType() == null && !nowUser.getUsername().equals("admin")){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.CAN_NOT_CREATE_USER));
            return result;
        }
        if (StringUtils.isEmpty(user.getUsername())) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_NAME_IS_NULL));
            return result;
        }
        if (StringUtils.isEmpty(user.getPassword())) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.PASS_IS_NULL));
            return result;
        }else {
            String password = user.getPassword();
            String encryptPassword = Util.encryptPassword(password);
            user.setPassword(encryptPassword);
        }
        if (null != userRepository.findByUsername(user.getUsername())) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_NAME_IS_EXIST));
            return result;
        }

        if (user.getLevel() == null) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.USER_NOT_HAS_LEVEL));
            return result;
        }
        if (user.getUserType() == null) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.USER_NOT_HAS_TYPE));
            return result;
        }

        user.setCreateDate(DateUtil.format(new Date()));
        User u = userRepository.save(user);
        if (null != u) {
            if(user.getUserType().equals(UserType.APP)){
                u.setToken(tokenService.getToken(u, appId));
            }
            userRepository.save(u);
            //新建用户的时候默认给用户创建一个site1的区域
            this.updateUserSite(u.getId(), Arrays.asList(1));
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
            return result;
        }
        result.setCode(StatusConstant.FAILED);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
        return result;
    }

    /**
     * 添加用户
     *
     * @param user
     * @return
     */
    public void updateToken(User user) {
        //Query searchQuery = new Query(Criteria.where("id").is(user.getId()));
        //Update update = new Update();
        //update.set("token", Util.encryptPassword(user.getToken()));

        //template.updateMulti(searchQuery, update, User.class);
        userRepository.save(user);
    }

    public ResultDTO changeLanguage(User user){
        ResultDTO result = new ResultDTO();
        if (null != userRepository.save(user)) {
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
            return result;
        }
        return result;

    }

    /**
     * 更新用户
     *
     * @param user
     * @return
     */
    public ResultDTO updateUser(User user) {
        User loginUser = UserThreadLocalManager.getUser();
        ResultDTO result = new ResultDTO();
        if (StringUtils.isEmpty(user.getId())) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }

        User us = userRepository.findUserById(user.getId());
        if (us == null) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }
        if (!StringUtils.isEmpty(user.getUsername())) {
            if (user.getUsername().equals("admin") && user.getDisable() != null && user.getDisable()) {
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.USER_CAN_NOT_SET_TO_DISABLE));
                return result;
            }
            User u = userRepository.findByUsername(user.getUsername());
            if (null != u && !u.getId().equals(user.getId())) {
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_NAME_IS_EXIST));
                return result;
            }
            us.setUsername(user.getUsername());
        }

        if (!StringUtils.isEmpty(user.getLanguage())) {
            us.setLanguage(user.getLanguage());
        }
        if (!StringUtils.isEmpty(user.getPassword()) && !user.getPassword().equals(us.getPassword()) && !Util.encryptPassword(user.getPassword()).equals(us.getPassword())) {
            String password = user.getPassword();
            String encryptPassword = Util.encryptPassword(password);
            us.setPassword(encryptPassword);
        }
        if (!StringUtils.isEmpty(user.getEmail())) {
            us.setEmail(user.getEmail());
        }
        if (user.getCurrentSiteMap() != null) {
            us.setCurrentSiteMap(user.getCurrentSiteMap());
        }
        if (!StringUtils.isEmpty(user.getDescription())) {
            us.setDescription(user.getDescription());
        }
        if (user.getDisable() != null) {
            us.setDisable(user.getDisable());
        }
        if (user.getUserTimeZone() != null) {
            us.setUserTimeZone(user.getUserTimeZone());
        }
        if (user.getLevel() != null){

            if(us.getLevel() <= loginUser.getLevel().intValue()
                    && user.getLevel().intValue() <= loginUser.getLevel().intValue()
                    && (loginUser.getAdminType() != null || loginUser.getUsername().equals("admin"))){
                us.setLevel(user.getLevel());
            }else{
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.CAN_NOT_CREATE_LEVEL_USER));
                return result;
            }
        }
        if(user.getAdminType() != null){
            if(us.getLevel() > loginUser.getLevel()){
                result.setCode(StatusConstant.FAILED);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.CAN_NOT_CREATE_ADMIN_USER));
                return result;
            }else{
                us.setAdminType(user.getAdminType());
                if(user.getAdminType().equals(AdminType.SUPERMANAGER) && loginUser.getLevel().intValue() >= 2){
                    us.setLevel(2);
                }else if(user.getAdminType().equals(AdminType.MANAGER) && loginUser.getLevel().intValue() >= 1){
                    us.setLevel(1);
                }else if(user.getAdminType().equals(AdminType.USER) && loginUser.getLevel().intValue() > 0){
                    us.setLevel(0);
                }else{
                    result.setCode(StatusConstant.FAILED);
                    result.setMessage(PropertyUtil.getMessage(MessageConstant.CAN_NOT_CREATE_ADMIN_USER));
                    return result;
                }
            }
        }

        if(user.getUserType() != null){
            us.setUserType(user.getUserType());
        }
        us.setExpireDate(user.getExpireDate());
        us.setUpdateDate(DateUtil.format(new Date()));
        if (null != userRepository.save(us)) {
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
            return result;
        }
        result.setCode(StatusConstant.FAILED);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
        return result;
    }

    public ResultDTO changePassword(User user){
        ResultDTO result = new ResultDTO();
        result.setCode(StatusConstant.FAILED);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
        if (StringUtils.isEmpty(user.getId())) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }
        User us = userRepository.findUserById(user.getId());
        if (us == null) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }

        User loginUser = UserThreadLocalManager.getUser();
        if(loginUser.getUsername().equals("admin") ||
                (loginUser.getAdminType() != null && loginUser.getLevel().intValue() >= user.getLevel().intValue())){
            Query searchQuery = new Query(Criteria.where("id").is(user.getId()));
            Update update = new Update();
            update.set("password", Util.encryptPassword(user.getPassword()));

            template.updateMulti(searchQuery, update, User.class);
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
            return result;
        }else{
            return result;
        }
    }

    public ResultDTO changeSite(Integer siteId,String scene,User user){
        ResultDTO result = new ResultDTO();
        result.setCode(StatusConstant.FAILED);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
        if (StringUtils.isEmpty(user.getId())) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }
        User us = userRepository.findUserById(user.getId());
        if (us == null) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }

        us.changeSite(scene,siteId);
        userRepository.save(us);

        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 修改用户关联的区域权限
     *
     * @param userId
     * @param sites
     */
    public void updateUserSite(String userId, List<Integer> sites) {
        User user = userRepository.findUserById(userId);
        if (user != null && user.getCurrentSiteMap() != null) {
            Iterator<String> siteIter = user.getCurrentSiteMap().keySet().iterator();
            boolean flag = false;
            while (siteIter.hasNext()){
                String scene = siteIter.next();
                if(scene != null){
                    Integer siteId = user.getCurrentSiteMap().get(scene);
                    if(siteId != null && !sites.contains(siteId)){
                        siteIter.remove();
                        user.getCurrentSiteMap().remove(scene);
                        flag = true;
                    }
                }
            }
            if(flag){
                userRepository.save(user);
            }
        }
        List<UserSite> userSites = userSiteService.getUserSiteByUserId(userId);
        for(UserSite userSite : userSites){
            if(!sites.contains(userSite.getSiteId())){
                userSiteService.deleteUserSiteById(userSite.getId());
            }
        }
        for(Integer siteId : sites){
            UserSite userSite = userSiteService.getUserSites(userId,siteId);
            if(userSite == null){
                userSite = new UserSite();
                userSite.setUserId(userId);
                userSite.setSiteId(siteId);
                userSiteService.saveUserSite(userSite);
            }
        }
    }

    /**
     * 修改用户关联的区域权限
     *
     * @param userId
     * @param sites
     */
    public void collectUserSite(String userId, List<Integer> sites, boolean isCollect) {
        if (!CollectionUtils.isEmpty(sites)) {
            for (Integer siteId : sites) {
                UserSite userSite = userSiteService.getUserSites(userId,siteId);
                if(userSite == null){
                    userSite = new UserSite();
                    userSite.setUserId(userId);
                    userSite.setSiteId(siteId);
                }
                userSite.setCollect(isCollect);
                userSiteService.saveUserSite(userSite);
            }
        }
    }


    /**
     * 删除用户
     *
     * @param id
     * @return
     */
    public ResultDTO deleteUserByid(String id) {
        ResultDTO result = new ResultDTO();
        result.setCode(StatusConstant.FAILED);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.FAILED));
        User loginUser = UserThreadLocalManager.getUser();
        if(loginUser != null && loginUser.getUserType().equals(UserType.USER) && loginUser.getAdminType() == null){
            return result;
        }
        User deleteUser = userRepository.findUserById(id);
        if(AdminType.ADMIN.equals(deleteUser.getAdminType())){
            return result;
        }
        if(deleteUser.getLevel().intValue() > loginUser.getLevel().intValue()){
            return result;
        }
        userRepository.deleteById(id);
        List<UserSite> userSites = userSiteService.getUserSiteByUserId(id);
        if (!CollectionUtils.isEmpty(userSites)) {
            for (UserSite userSite : userSites) {
                userSiteService.deleteUserSiteById(userSite.getId());
            }
        }

        String userName = deleteUser.getUsername();
        quickTaskRepository.deleteAllByCreatedByUser(userName);


        //删除用户相关的角色权限
        userRoleService.deleteAllByUserId(id);
        warehouseRoleService.deleteAllByUserId(id);


        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 查询用户
     *
     * @param pageable
     * @param userDTO
     * @return
     */
    public List<User> queryUserList(SpringDataPageable pageable, UserRequestDTO userDTO) {
        User loginUser = UserThreadLocalManager.getUser();
        Criteria criteria = new Criteria();
        Query query = new Query();
        List<Sort.Order> orders = new ArrayList<Sort.Order>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "createDate"));
        //Sort sort = new Sort(orders);
        Sort sort = Sort.by(orders);
        if (null != sort) {
            query.with(sort);
        }
        if (!StringUtils.isEmpty(userDTO.getUsername())) {
            criteria.and("username").is(userDTO.getUsername());
        }
        if(loginUser != null && loginUser.getUserType().equals(UserType.USER)){
            criteria.and("level").lte(loginUser.getLevel());
        }
        query.addCriteria(criteria);
        //pageable.setSort(sort);
        //long count = template.count(query, User.class);
        List<User> list = template.find(query, User.class);
        List<Site> sites;
        for (User user : list){
            sites = new ArrayList<>();
            List<UserSite> userSites = userSiteService.getUserSiteByUserId(user.getId());
            if (!org.apache.commons.collections.CollectionUtils.isEmpty(userSites)) {
                for (UserSite userSite : userSites) {
                    Site site = siteService.querySiteBySiteId(userSite.getSiteId());
                    site.setCollect(userSite.isCollect());
                    sites.add(site);
                }
            }
            user.setSites(sites);
            UserRole userRole = userRoleRepository.findUserRoleByUserId(user.getId());
            List<String> allRole = new ArrayList<>();
            if (userRole != null){
                List<Role> allByIdIn = roleRepository.findAllByIdIn(userRole.getRoleIds());
                allRole = allByIdIn.stream().map(Role::getLabel).collect(Collectors.toList());
            }
            user.setRoles(allRole);
            String language = user.getLanguage();
            user.setLanguageName(i18nService.getValueFromI18n(com.dao.translate.MessageConstant.PLATFORM_SSO_USER_LANGUAGE + language));
        }
        //将集合与分页结果封装
        //Page<User> pagelist = new PageImpl<User>(list, pageable, count);
        return list;
    }

    /**
     * 校验用户site权限
     *
     * @param siteId
     * @return
     */
    public Boolean checkUserSiteAuth(Integer siteId) {
        User user = UserThreadLocalManager.getUser();
        List<UserSite> userSites = userSiteService.getUserSiteByUserId(user.getId());
        if (CollectionUtils.isEmpty(userSites)) {
            return false;
        }
        for (UserSite userSite : userSites) {
            if (userSite.getSiteId() == siteId) {
                return true;
            }
        }
        return false;
    }

    /**
     * 查询所有用户
     *
     * @return
     */
    public List<User> queryAllUser() {
        User loginUser = UserThreadLocalManager.getUser();
        Criteria criteria = new Criteria();
        Query query = new Query();
        if(loginUser != null && loginUser.getUserType().equals(UserType.USER)){
            criteria.and("level").lte(loginUser.getLevel());
        }
        query.addCriteria(criteria);
        return template.find(query,User.class);
    }

    /**
     * 获取用户角色列表
     *
     * @param userId
     * @return
     */
    public UserRoleResponseDTO getUserRoleList(String userId) {
        return userRoleService.getUserRoleList(userId);
    }

    /**
     * 用户授权角色
     *
     * @param userRoleDTO
     * @return
     */
    public ResultDTO authRole(UserRoleDTO userRoleDTO) {
        ResultDTO result = new ResultDTO();

        User user = userRepository.findUserById(userRoleDTO.getUserId());
        if (user == null) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }

        //先清除原先的角色权限
        userRoleService.deleteAllByUserId(userRoleDTO.getUserId());

        //添加角色权限
        UserRole userRole = new UserRole();
        userRole.setUserId(userRoleDTO.getUserId());
        userRole.setRoleIds(userRoleDTO.getRoleIds());
        userRoleService.addUserRole(userRole,user);

        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 获取用户仓库列表
     *
     * @param userId
     * @return
     */
    public UserWarehouseDTO getWarehouseList(String userId) {
        return warehouseRoleService.getWarehouseList(userId);
    }

    /**
     * 获取用户仓库角色列表
     *
     * @param userId
     * @param warehouseCode
     * @return
     */
    public WarehouseRoleDTO getWarehouseRoleList(String userId, String warehouseCode) {
        return warehouseRoleService.getWarehouseRoleList(userId, warehouseCode);
    }

    /**
     * 用户授权仓库角色
     *
     * @param warehouseRoleDTO
     * @return
     */
    public ResultDTO authWarehouseRole(WarehouseRoleDTO warehouseRoleDTO) {
        ResultDTO result = new ResultDTO();

        User user = userRepository.findUserById(warehouseRoleDTO.getUserId());
        if (user == null) {
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return result;
        }

        Warehouse warehouse = warehouseRepository.findByCode(warehouseRoleDTO.getWarehouseCode());
        if (warehouse == null) {
            //仓库不存在
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.WAREHOUSE_NOT_EXIST));
            return result;
        }

        //先清除原先的仓库角色权限
        warehouseRoleService.deleteAllByUserIdAndWarehouseCode(warehouseRoleDTO.getUserId(), warehouseRoleDTO.getWarehouseCode());

        //添加仓库角色权限
        WarehouseRole warehouseRole = new WarehouseRole();
        warehouseRole.setUserId(warehouseRoleDTO.getUserId());
        warehouseRole.setWarehouseCode(warehouseRoleDTO.getWarehouseCode());
        warehouseRole.setRoleIds(warehouseRoleDTO.getRoleIds());
        warehouseRoleService.addWarehouseRole(warehouseRole);

        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }


    public List<UserRole> getAllUserRoleList() {
       return this.userRoleService.getUserRoleList();
    }
}
