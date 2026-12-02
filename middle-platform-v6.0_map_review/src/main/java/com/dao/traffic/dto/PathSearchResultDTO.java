package com.dao.traffic.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Jie.Tan
 * @date 2025/6/24 17:33
 */
@Data
public class PathSearchResultDTO {

    boolean isSuccess;

    List<String> locationIds = new ArrayList<>();

    List<String> openList = new ArrayList<>();

    List<String> closeList = new ArrayList<>();

}
