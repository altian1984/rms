package com.dao.common;

import lombok.Data;

/**
 * Created by Theo Zhang on 2019/1/25.
 */
@Data
public class SearchPageParam {

    private Integer size = 10;

    private Integer current = 1;

    private static final int MAX_PAGE_SIZE = 500;

    public boolean pageSizeCheck() {
        return size > 0 && size <= MAX_PAGE_SIZE;
    }
}
