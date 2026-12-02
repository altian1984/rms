package com.dao.common.dto;

import lombok.Data;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/12
 */
@Data
public class PageParamBaseDTO {

    // 每页数量
    private Integer size = 20;

    // 当前页
    private Integer current = 1;

    // 每页最大数量
    private static final int MAX_PAGE_SIZE = 1000;

    public boolean pageSizeCheck() {
        return size > 0 && size <= MAX_PAGE_SIZE;
    }
}
