package com.dao.webhook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StoreChangePushDTO {
    /**
     * siteId
     */
    private Integer siteId;

    /**
     * 储位名称
     */
    private String storeCode;

    /**
     * 载具code
     */
    private String loadCode;

}
