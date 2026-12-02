package com.dao.template.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author：wangrifeng
 * @date: 2020/4/27
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CachedFormTemplate {

    private FormTemplate formTemplate;

    private String md5;
}
