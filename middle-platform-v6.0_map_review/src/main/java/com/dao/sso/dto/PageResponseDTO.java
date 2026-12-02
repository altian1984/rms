package com.dao.sso.dto;

import lombok.Data;

import java.util.List;


@Data
public class PageResponseDTO<T> {

    private List<T> list;
    private PageDTO page;
}
