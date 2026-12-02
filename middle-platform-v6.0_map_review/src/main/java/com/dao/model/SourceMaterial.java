package com.dao.model;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.util.DateUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SourceMaterial {

    @Id
    private String id;

    private Integer siteId;

    private String name;

    private String type;

    private String base64;

    private String createUser = UserThreadLocalManager.getUserName();

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime = LocalDateTime.now();
}
