package com.dao.sso.controller.system;

import com.dao.common.dto.PageResponseDTO;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.UserLoginHistoryRequestDTO;
import com.dao.sso.entity.UserLoginHistory;
import com.dao.sso.service.UserLoginHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/userLoginHistory")
public class UserLoginHistoryController extends BaseController<UserLoginHistory> {



    @Autowired
    private UserLoginHistoryService userLoginHistoryService;



    /**
     * 查询用户登录记录
     *
     * @param
     * @return
     */
    @PostMapping(value = "/getLoginHistory", produces = MediaType.APPLICATION_JSON_VALUE)
    public String getLoginHistory(@RequestBody UserLoginHistoryRequestDTO userLoginHistoryRequestDTO) {
        ResultDTO result = failedResult();
        if (null != userLoginHistoryRequestDTO) {
            PageResponseDTO<UserLoginHistory> page = userLoginHistoryService.findHistory(userLoginHistoryRequestDTO);
            return toJson(page);
        }
        return toJson(result);
    }


}
