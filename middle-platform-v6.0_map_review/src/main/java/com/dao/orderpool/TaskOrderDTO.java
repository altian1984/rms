package com.dao.orderpool;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskOrderDTO {
    private List<String> taskOrderIds;

    private List<String> taskOrderCodes;

    private Integer priority;

    private Integer siteId;
}
