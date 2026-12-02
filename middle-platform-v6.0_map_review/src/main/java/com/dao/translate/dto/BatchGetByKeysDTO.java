package com.dao.translate.dto;

import lombok.Data;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/19
 */
@Data
public class BatchGetByKeysDTO {

    private String appCode;

    private List<String> languageKeys;

    private String languageType;
}
