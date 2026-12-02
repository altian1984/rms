package com.dao.translate.dto;

import lombok.Data;

import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/12
 */
@Data
public class BatchImportTranslationDTO {

    /**
     * appCode
     */
    private String appCode;

    /**
     * 标识导入到集合的方式，true表示合并, false表示直接替换
     */
    private Boolean merge = true;

    /**
     * 翻译详情
     */
    private Map<String, Map<String, String>> translationDetail;
}
