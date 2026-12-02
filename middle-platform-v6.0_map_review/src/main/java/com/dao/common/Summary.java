package com.dao.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Summary {

    private Integer totalCount;

    private Integer successCount = 0;

    private Integer failedCount = 0;
}
