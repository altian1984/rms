package com.dao.common;

import lombok.Data;

import java.util.List;

/**
 * Created by Theo Zhang on 2019/1/25.
 */
@Data
public class PageResponseData<T> {
    private List<T> list;
    private PageInfo page;

    @Data
    class PageInfo {
        private Integer currentPage;
        private Integer size;
        private Integer totalElements;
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

    public Integer getCurrentPage(){
        return this.page.currentPage;
    }

    public Integer getSize(){
        return this.page.size;
    }

    public Integer getTotalElements(){
        return this.page.totalElements;
    }

    public Integer getTotalPages(){
        return this.page.totalPages;
    }

}
