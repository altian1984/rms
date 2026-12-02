package com.dao.sso.dto;

import lombok.Data;

@Data
public class PageDTO {

    private Integer totalPages;
    private Integer current;
    private Integer size;
    private Long totalElements;
}
