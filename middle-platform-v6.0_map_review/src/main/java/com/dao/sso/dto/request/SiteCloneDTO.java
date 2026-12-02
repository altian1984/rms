package com.dao.sso.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SiteCloneDTO {

    private Integer sourceSiteId;

    private String sourceScene;

    private Integer targetSiteId;

    private String targetScene;

    private boolean needClear = true;
}
