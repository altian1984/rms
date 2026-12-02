package com.dao.sso.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author altian
 * @date 2020-08-06 20:41
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserLoginHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @Id
    private String id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 类型
     */
    private String type;

    /**
     * 时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime operationTime = LocalDateTime.now();


    /**
     * 备注
     */
    private String comment;

}
