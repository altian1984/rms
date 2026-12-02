package com.dao.common.dto;

import lombok.Data;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/12
 */

@Data
public class PageResponseDTO<T> {

    //数据列表
    private List<T> list;

    //页面信息
    private PageInfo page;

    @Data
    class PageInfo {
        //当前页面
        private Integer currentPage;
        //当前页数量
        private Integer size;
        //总数量
        private Integer totalElements;
        //总页数
        private Integer totalPages;
    }

    public void setContent(List<T> list, Integer currentPage, Integer size, Integer totalElements, Integer totalPages) {
        this.list = list;
        PageInfo pageInfo = new PageInfo();
        pageInfo.setCurrentPage(currentPage);
        pageInfo.setSize(size);
        pageInfo.setTotalElements(totalElements);
        pageInfo.setTotalPages(totalPages);
        this.page = pageInfo;
    }
}
