package com.dao.translate.entity;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/13
 */
@Data
public class AppLanguage extends BaseEntity {

    @Id
    private String id;

    private String appName;

    private String appCode;

    /**
     * app可用的语言种类
     */
    private List<String> languages;

}
