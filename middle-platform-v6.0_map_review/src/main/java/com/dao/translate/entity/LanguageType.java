package com.dao.translate.entity;


import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/11
 */
@Data
@AllArgsConstructor
@NoArgsConstructor

public class LanguageType extends BaseEntity {

    @Id
    private String id;

    /**
     * language的名字
     */
    private String name;

    /**
     * language 的值,例:zh-CN
     */
    private String code;

    private String icon;

}
