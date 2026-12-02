package com.dao.sso.controller.system;

import com.auth0.jwt.JWT;
import com.dao.certificate.CertificateInfo;
import com.dao.certificate.VerificationRepository;
import com.dao.certificate.entity.Verification;
import com.dao.certificate.service.SystemInfoService;
import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.SsoException;
import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserLoginToken;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.UpdateUserDefaultSiteReq;
import com.dao.sso.dto.request.UserRequestDTO;
import com.dao.sso.dto.request.UserRoleDTO;
import com.dao.sso.dto.request.UserSiteDTO;
import com.dao.sso.dto.response.UserDTO;
import com.dao.sso.dto.response.WarehouseRoleDTO;
import com.dao.sso.entity.*;
import com.dao.sso.service.*;
import com.dao.translate.I18nService;
import com.dao.util.DateUtil;
import com.dao.util.PropertyUtil;
import com.dao.util.Util;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.*;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/user")
public class UserController extends BaseController<User> {

    @Autowired
    private UserService userService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SiteService siteService;

    @Autowired
    private UserSiteService userSiteService;

    @Autowired
    private EnvironmentService environmentService;

    @Autowired
    private UserRoleService userRoleService;

    @Autowired
    private WarehouseRoleService warehouseRoleService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private UserLoginHistoryService userLoginHistoryService;

    @Autowired
    private SystemInfoService systemInfoService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private VerificationRepository verificationRepository;
    /**
     * 登录
     *
     * @param userDTO
     * @param response
     * @return
     */
    @PassToken
    @PostMapping(value = "/login", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<ResultDTO> login(@RequestBody UserRequestDTO userDTO, HttpServletResponse response, HttpServletRequest httpServletRequest) {
        //ResultLoginDTO resultDTO = new ResultLoginDTO();
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode(StatusConstant.FAILED);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        List<User> users = userService.queryUserList(null, userDTO);
        User loginUser = null;
        if(!CollectionUtils.isEmpty(users)){
            loginUser = users.get(0);
        }
//        if (!userDTO.getUsername().equals("admin")) {
//            if(loginUser != null && loginUser.getLevel() != 2){
//                LimitValidationDTO message = null;
//                try {
//                    SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//                    //SystemInfoDTO systemInfoDTO = systemInfoService.getSystemInfoDTO();
//                    message = systemInfoService.checkExpiryTime(systemInfoDTO);
//                } catch (Exception e) {
//                    e.printStackTrace();
//                }
//                if (message != null && !message.isValid()) {
//                    resultDTO.setCode(StatusConstant.FAILED);
//                    resultDTO.setMessage(message.getMessage());
//                     return new ResponseEntity<>(resultDTO, HttpStatus.OK);
//                }
//            }
//        }
        Verification verification = commonSiteMemoryManager.getVerification();
        List<Verification> verifications = verificationRepository.findAll();
        if (!CollectionUtils.isEmpty(verifications) && verification == null){
            resultDTO.setMessage(i18nService.getValueFromI18n(com.dao.translate.MessageConstant.PLATFORM_CERTIFICATE_NOT_PREPARE));
            userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", com.dao.translate.MessageConstant.PLATFORM_CERTIFICATE_NOT_PREPARE);
            return new ResponseEntity<>(resultDTO, HttpStatus.OK);
        }
        //判断证书是不是usb模式，并且有没有插入usb
//        if (verification != null){
//            SystemInfoDTO systemInfoDTO = verification.getSystemInfoDTO();
//            if (systemInfoDTO != null){
//                String usbDevice = systemInfoDTO.getUsbDevice();
//                if (!StringUtils.isEmpty(usbDevice)){
//                    Boolean readUsbInfo = systemInfoService.getReadUsbInfo(usbDevice);
//                    commonSiteMemoryManager.setUsbDevice(readUsbInfo);
//                    if (!readUsbInfo){
//                        resultDTO.setMessage(i18nService.getValueFromI18n("platform.certificate." + MessageConstant.NO_READUSB));
//                        return new ResponseEntity<>(resultDTO, HttpStatus.OK);
//                    }
//                }
//            }
//        }
        User user = userService.findByUsername(userDTO.getUsername());
        if (user == null) {
            resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", MessageConstant.LOGIN_USER_EXIST);

            return new ResponseEntity<>(resultDTO, HttpStatus.OK);
        } else {
            if (UserType.APP.equals(user.getUserType())){
                resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.USER_IS_APP_TYPE));
                userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", MessageConstant.USER_IS_APP_TYPE);
                return new ResponseEntity<>(resultDTO, HttpStatus.OK);
            }
            if (user.getDisable() != null && user.getDisable()) {
                resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.USER_IS_DISABLE));
                userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", MessageConstant.USER_IS_DISABLE);
                return new ResponseEntity<>(resultDTO, HttpStatus.OK);
            }
            if (!user.getPassword().equals(Util.encryptPassword(userDTO.getPassword()))) {
                resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_PASSWORD_ERROR));
                userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", MessageConstant.LOGIN_PASSWORD_ERROR);
                return new ResponseEntity<>(resultDTO, HttpStatus.OK);
            }
            if (!StringUtils.isEmpty(userDTO.getAppCode())) {
                Boolean isUserHasRole = userRoleService.checkUserHasRoleByAppCode(user.getId(), userDTO.getAppCode());
                if (!isUserHasRole) {
                    resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.USER_NOT_HAS_ROLE));
                    userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", MessageConstant.USER_NOT_HAS_ROLE);
                    return new ResponseEntity<>(resultDTO, HttpStatus.OK);
                }
            }
            long time = System.currentTimeMillis();
            if (user.getExpireDate() != null && user.getExpireDate() < time){
                resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.USER_IS_EXPIRE));
                userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", MessageConstant.USER_IS_EXPIRE);
                return new ResponseEntity<>(resultDTO, HttpStatus.OK);
            }
            String appId = httpServletRequest.getHeader("appId");
            if (StringUtils.isEmpty(appId)){
                appId = "default";
            }
            String token = tokenService.getToken(user, appId);
            response.setStatus(Integer.valueOf(StatusConstant.STATUS_200));
            resultDTO.setCode(StatusConstant.SUCCESS);
            response.setHeader("Authorization", token);
            response.addHeader("Access-Control-Expose-Headers", "*");
            resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_SUCCESS));
            //resultDTO.setAuthorization(token);
            Map<String, Object> map = new HashMap<>();
            map.put("authorization", token);
            resultDTO.setData(map);
            Map<String, String> appTokenMap = user.getAppTokenMap();
            if (CollectionUtils.isEmpty(appTokenMap)){
                appTokenMap = new HashMap<>();
                if (user.getToken() != null){
                    token = user.getToken();
                }
            }
            appTokenMap.put(appId,token);
            user.setAppTokenMap(appTokenMap);
            user.setToken(token);
            user.setUpdateDate(DateUtil.format(new Date()));
            List<Site> sites = new ArrayList<>();
            List<UserSite> userSites = userSiteService.getUserSiteByUserId(user.getId());
            if (!CollectionUtils.isEmpty(userSites)) {
                for (UserSite userSite : userSites) {
                    Site site = siteService.querySiteBySiteId(userSite.getSiteId());
                    site.setCollect(userSite.isCollect());
                    sites.add(site);
                }
            }
            user.setSites(sites);
            userService.updateToken(user);
            UserThreadLocalManager.setUser(user);
            UserDTO commonUserDTO = userTransformCommonUserDTO(user, null, null);
            map.put("user", commonUserDTO);
            resultDTO.setData(map);
            userLoginHistoryService.saveUserLoginHistory(userDTO.getUsername(), "login", MessageConstant.LOGIN_SUCCESS);
            return new ResponseEntity<>(resultDTO, HttpStatus.OK);
        }
    }

    /**
     * 注销
     *
     * @param token
     * @return
     */
    @GetMapping(value = "/logout", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<ResultDTO> logout(String token) {
        //ResultLoginDTO resultDTO = new ResultLoginDTO();
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode(StatusConstant.FAILED);
        Map<String, String> map = new HashMap<>();
        map.put("authorization", token);
        resultDTO.setData(map);
        //resultDTO.setAuthorization(token);
        String userId = null;
        String appId = null;
        try {
            userId = JWT.decode(token).getAudience().get(0);
            if(JWT.decode(token).getAudience().size() != 1){
                appId = JWT.decode(token).getAudience().get(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (appId == null){
            appId = "default";
        }
        if (null == userId) {
            resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.NO_TOKEN));
            return new ResponseEntity<>(resultDTO,HttpStatus.OK);
        }
        User user = userService.findUserById(userId);
        if (null == user) {
            resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
            return new ResponseEntity<>(resultDTO,HttpStatus.OK);
        }
        if (!token.equals(user.getAppTokenMap().get(appId))) {
            resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.NO_TOKEN));
        } else {
            resultDTO.setCode(StatusConstant.SUCCESS);
            user.setToken(null);
            Map<String, String> appTokenMap = user.getAppTokenMap();
            appTokenMap.put(appId,null);
            user.setUpdateDate(DateUtil.format(new Date()));
            userService.updateToken(user);

        }
        userLoginHistoryService.saveUserLoginHistory(user.getUsername(), "logout", MessageConstant.LOGOUT_SUCCESS);
        return new ResponseEntity<>(resultDTO,HttpStatus.OK);
    }

    /**
     * 添加用户
     *
     * @param user
     * @return
     */
    @PostMapping(value = "/addUser", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<ResultDTO> addUser(@RequestBody User user, HttpServletRequest httpServletRequest) {
        ResultDTO resultDTO = failedResult();
        if (null != user) {
            String appId = httpServletRequest.getHeader("appId");
            if(StringUtils.isEmpty(appId)){
                appId = "default";
            }
            resultDTO = userService.saveUser(user, appId);
        }
        return new ResponseEntity<>(resultDTO, HttpStatus.OK);
    }

    /**
     * 更新用户
     *
     * @param user
     * @return
     */
    @PostMapping(value = "/updateUser", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResponseEntity<ResultDTO> updateUser(@RequestBody User user) {
        ResultDTO resultDTO = failedResult();
        if (null != user) {
            resultDTO = userService.updateUser(user);
        }
        return new ResponseEntity<>(resultDTO, HttpStatus.OK);
    }

    /**
     * 删除用户
     *
     * @param id
     * @return
     */
    @GetMapping(value = "/deleteUser", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteUser(String id) {
        ResultDTO resultDTO = failedResult();
        if (!StringUtils.isEmpty(id)) {
            resultDTO = userService.deleteUserByid(id);
        }
        return toJson(resultDTO);
    }

    /**
     * 查询用户分页
     *
     * @param
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryUserList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryUserlist(UserRequestDTO userDTO) {
        ResultDTO result = failedResult();
        //PageResponseDTO<User> pageResponseDTO = null;
        SpringDataPageable pageable = getPageable();
        if (null != userDTO) {
            List<User> page = userService.queryUserList(pageable, userDTO);
            //pageResponseDTO = getPageObject(pageable, page);
            return toJson(page);
        }
        return toJson(result);
    }

    /**
     * 查询所有用户
     *
     * @param
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryAllUser", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryAllUser() {
        List<User> users = userService.queryAllUser();
        return toJson(users);
    }

    /**
     * 查询所有用户对应的邮箱
     *
     * @param
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryAllUserEmails", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public Map<String,String> queryAllUserEmails() {
        List<User> users = userService.queryAllUser();
        Map<String,String> userEmailMap = new HashMap<>();
        users.forEach(item->{
            String userName = item.getUsername();
            String email = item.getEmail();
            userEmailMap.put(userName,email == null ?"":email);
        });
        return userEmailMap;
    }


    /**
     * 查询用户
     *
     * @param
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryUserById", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryUserById(String id) {
        ResultDTO result = failedResult();
        if (null != id) {
            User loginUser = UserThreadLocalManager.getUser();
            User user = userService.findUserById(id);
            if (user.getLevel().intValue() <= loginUser.getLevel().intValue()) {
                return toJson(user);
            }
        }
        return toJson(result);
    }

    /**
     * 修改用户当前语言
     *
     * @return
     */
    @PassToken
    @GetMapping(value = "/queryUserByToken", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String queryUserByToken(HttpServletRequest httpServletRequest) {
        String token = httpServletRequest.getHeader("Authorization");
        token = token.replaceFirst("Bearer", "").trim();
        String userId = JWT.decode(token).getAudience().get(0);
        User user = userService.findUserById(userId);
        if (!token.equals(user.getToken())){
            //token过期
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
        }
        UserDTO userDTO = userTransformCommonUserDTO(user, null, null);
        return toJson(userDTO);
    }

    /**
     * 修改用户语言
     *
     * @param username
     * @param language
     * @return
     */
    @GetMapping(value = "/updateLanguage", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public ResultDTO updateLanguage(String username, String language) {
        return null;
    }

    /**
     * 查询语言list
     *
     * @return
     */
    @GetMapping(value = "/selectLanguageList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public List<String> selectLanguageList() {
        return null;
    }

    /**
     * 权限认证
     *
     * @return
     */
    @PostMapping(value = "/authentication", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String authentication(String token, String warehouseCode) {
        String userId = JWT.decode(token).getAudience().get(0);
        User user = userService.findUserById(userId);
        if (!user.getUsername().equals("admin")) {
            if(user != null && user.getLevel() != 2){
                LimitValidationDTO message = null;
                try {
                    CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
                    //SystemInfoDTO systemInfoDTO = systemInfoService.getSystemInfoDTO();
                    message = systemInfoService.checkExpiryTime(systemInfoDTO);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (message != null && !message.isValid()) {
                    return null;
                }
            }
        }
        token = token.replaceFirst("Bearer", "").trim();
        if (!token.equals(user.getToken().trim())) {
            System.err.println("token isn't same. ");
            return null;
        }
        System.err.println("token is same. ");
        UserDTO userDTO = userTransformAuthorityUserDTO(user, warehouseCode);
        return toJson(userDTO);
    }

    /**
     * 修改用户当前区域
     *
     * @return
     */
    @PostMapping(value = "/updateUserCurrentSite", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateUserCurrentSite(String token, Integer siteId, String scene) {
        String userId = JWT.decode(token).getAudience().get(0);
        User user = userService.findUserById(userId);
        ResultDTO resultDTO = userService.changeSite(siteId,scene,user);
        return toJson(resultDTO);
    }

    /**
     * 修改用户默认区域
     *
     * @return
     */
    @PostMapping(value = "/updateUserDefaultSite", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateUserDefaultSite(@RequestBody UpdateUserDefaultSiteReq updateUserDefaultSiteReq) {
        if (updateUserDefaultSiteReq != null) {
            String userId = JWT.decode(updateUserDefaultSiteReq.getToken()).getAudience().get(0);
            User user = userService.findUserById(userId);
            ResultDTO resultDTO = userService.changeSite(updateUserDefaultSiteReq.getSiteId(),updateUserDefaultSiteReq.getScene(),user);
            return toJson(resultDTO);
        }
        return toJson(failedResult());
    }

    /**
     * 修改用户当前语言
     *
     * @return
     */
    @PostMapping(value = "/updateUserCurrentLanguage", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateUserCurrentLanguage(HttpServletRequest httpServletRequest, String languageType) {
        String token = httpServletRequest.getHeader("Authorization");
        token = token.replaceFirst("Bearer", "").trim();
        String userId = JWT.decode(token).getAudience().get(0);
        User user = userService.findUserById(userId);
        user.setLanguage(languageType);
        ResultDTO resultDTO = userService.changeLanguage(user);
        return toJson(resultDTO);
    }

    /**
     * 修改用户当前语言
     *
     * @return
     */
    @PostMapping(value = "/changeUserPassword", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String changeUserPassword(String userId, String changePassword) {
        User user = userService.findUserById(userId);
        user.setPassword(changePassword);
        ResultDTO resultDTO = userService.changePassword(user);
        return toJson(resultDTO);
    }

    /**
     * 修改用户的区域权限
     *
     * @return
     */
    @PostMapping(value = "/updateUserSite", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String addUserSite(@RequestBody UserSiteDTO userSiteDTO) {
        ResultDTO resultDTO = failedResult();
        if (userSiteDTO != null && !StringUtils.isEmpty(userSiteDTO.getUserId())) {
            userService.updateUserSite(userSiteDTO.getUserId(), userSiteDTO.getSites());
            resultDTO = successResult();
        }
        return toJson(resultDTO);
    }

    /**
     * 修改用户的区域收藏
     *
     * @return
     */
    @PostMapping(value = "/collectUserSite", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String collectUserSite(@RequestBody UserSiteDTO userSiteDTO) {
        ResultDTO resultDTO = failedResult();
        if (userSiteDTO != null && !StringUtils.isEmpty(userSiteDTO.getUserId())) {
            userService.collectUserSite(userSiteDTO.getUserId(), userSiteDTO.getSites(),userSiteDTO.isCollect());
            resultDTO = successResult();
        }
        return toJson(resultDTO);
    }

    /**
     * 获取当前用户信息
     *
     * @return
     */
    @RequestMapping(value = "/getUser", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public String getUser(@RequestParam(required = false) String appCode, String warehouse) {
        User user = UserThreadLocalManager.getUser();
        UserDTO userDTO = userTransformCommonUserDTO(user, appCode, warehouse);
        return toJson(userDTO);
    }

    /**
     * 获取用户角色列表
     *
     * @param userId
     * @return
     */
    @GetMapping(value = "/roleList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getUserRoleList(String userId) {
        ResultDTO resultDTO = failedResult();
        if (!StringUtils.isEmpty(userId)) {
            return toJson(userService.getUserRoleList(userId));
        }
        return toJson(resultDTO);
    }

    /**
     * 获取全部的userrole对象
     *
     * @return
     */
    @GetMapping(value = "/allRoleList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getUserRoleListByRole() {
        ResultDTO resultDTO = failedResult();
        return toJson(userService.getAllUserRoleList());
    }

    /**
     * 检查用户是否具有该app的角色
     *
     * @param userId
     * @return
     */
//    @GetMapping(value = "/checkUserHasRoleByAppCode", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
//    public String checkUserHasRoleByAppCode(@RequestParam String userId, @RequestParam AppCode appCode, @RequestParam(required = false) String code) {
//        ResultDTO resultDTO = failedResult();
//        if (!StringUtils.isEmpty(userId)) {
//            return toJson(userRoleService.checkUserHasRoleByAppCode(userId, appCode, code));
//        }
//        return toJson(resultDTO);
//    }

    /**
     * 用户授权角色
     *
     * @param userRoleDTO
     * @return
     */
    @PostMapping(value = "/roleAuthority", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String authRole(@RequestBody UserRoleDTO userRoleDTO) {
        ResultDTO resultDTO = failedResult();
        if (null != userRoleDTO) {
            resultDTO = userService.authRole(userRoleDTO);
        }
        return toJson(resultDTO);
    }

    /**
     * 获取用户仓库列表
     *
     * @param userId
     * @return
     */
    @GetMapping(value = "/warehouseList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getWarehouseList(String userId) {
        ResultDTO resultDTO = failedResult();
        if (!StringUtils.isEmpty(userId)) {
            return toJson(userService.getWarehouseList(userId));
        }
        return toJson(resultDTO);
    }

    /**
     * 获取用户仓库角色列表
     *
     * @param userId
     * @return
     */
    @GetMapping(value = "/warehouseRoleList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getWarehouseRoleList(String userId, String warehouseCode) {
        ResultDTO resultDTO = failedResult();
        if (!StringUtils.isEmpty(userId) && !StringUtils.isEmpty(warehouseCode)) {
            return toJson(userService.getWarehouseRoleList(userId, warehouseCode));
        }
        return toJson(resultDTO);
    }

    /**
     * 用户授权仓库角色
     *
     * @param warehouseRoleDTO
     * @return
     */
    @PostMapping(value = "/warehouseRoleAuthority", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String authWarehouseRole(@RequestBody WarehouseRoleDTO warehouseRoleDTO) {
        ResultDTO resultDTO = failedResult();
        if (null != warehouseRoleDTO) {
            resultDTO = userService.authWarehouseRole(warehouseRoleDTO);
        }
        return toJson(resultDTO);
    }

    /**
     * api调用获取所有角色信息
     *
     * @param appCode
     * @return
     */
    @GetMapping(value = "/api/roles", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getAllRoleListByApi(AppCode appCode) {
        return toJson(roleService.getAllRoleListByApi(appCode));
    }

    public UserDTO userTransformUserDTO(User user, String appCode) {
        UserDTO userDTO = null;
        if (user != null) {
            userDTO = new UserDTO();
            userDTO.setId(user.getId());
            userDTO.setCreateDate(user.getCreateDate());
            if(user.getCurrentSiteMap() != null){
                Map<String,Site> siteMap = new HashMap<>();
                for(Map.Entry<String,Integer> siteEntry : user.getCurrentSiteMap().entrySet()){
                    Site site = siteService.querySiteBySiteId(siteEntry.getValue());
                    siteMap.put(siteEntry.getKey(),site);
                }
                userDTO.setCurrentSiteMap(siteMap);
            }
            userDTO.setEmail(user.getEmail());
            userDTO.setLanguage(user.getLanguage());
            userDTO.setUsername(user.getUsername());
            userDTO.setDescription(user.getDescription());
            userDTO.setUpdateDate(user.getUpdateDate());
            if (user.getDisable() != null) {
                userDTO.setDisable(user.getDisable());
            }
            userDTO.setUserTimeZone(user.getUserTimeZone());
            userDTO.setAdminType(user.getAdminType());
            userDTO.setLevel(user.getLevel());
            userDTO.setUserType(user.getUserType());
            List<Site> sites = new ArrayList<>();
            List<UserSite> userSites = userSiteService.getUserSiteByUserId(user.getId());
            if (!CollectionUtils.isEmpty(userSites)) {
                for (UserSite userSite : userSites) {
                    Site site = siteService.querySiteBySiteId(userSite.getSiteId());
                    site.setCollect(userSite.isCollect());
                    sites.add(site);
                }
            }
            List<Environment> environmentList = null;
            if (appCode != null) {
                environmentList = environmentService.getEnvironmentListByUser(user.getId(), appCode);
            }
//            List<Environment> environmentList = environmentService.getEnvironmentListByUser(user.getId(), AppCode.WCS);
            userDTO.setEnvironments(environmentList);
            userDTO.setSites(sites);
        }
        return userDTO;
    }

    public UserDTO userTransformCommonUserDTO(User user, String appCode, String warehouseCode) {
        UserDTO userDTO = userTransformUserDTO(user, appCode);

        if (null != userDTO) {
            //设置用户相关的权限菜单
            if (StringUtils.isEmpty(warehouseCode)) {
                userDTO.setAuthorityKeys(userRoleService.getAuthorityKeys(user.getId()));
            } else {
                userDTO.setAuthorityKeys(warehouseRoleService.getAuthorityKeys(user.getId(), warehouseCode));
            }
        }

        return userDTO;
    }

    public UserDTO userTransformAuthorityUserDTO(User user, String warehouseCode) {
        UserDTO userDTO = userTransformUserDTO(user, null);

        if (null != userDTO) {
            //获取用户相关的角色信息
            userDTO.setRoleCodes(roleService.getAllUserRoleCodeList(user.getId(), warehouseCode));
        }

        return userDTO;
    }

}
