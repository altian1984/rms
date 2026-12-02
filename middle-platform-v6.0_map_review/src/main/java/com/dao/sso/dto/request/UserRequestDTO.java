package com.dao.sso.dto.request;

import com.dao.sso.entity.AppCode;
import lombok.Data;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@Data
public class UserRequestDTO {
    String username;
    String password;
    String type;
    String language;
    AppCode appCode;
}
