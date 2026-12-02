package com.dao.matrixMap;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SaveMapDTO {

    private String siteMapId;

    private String areaCode;

    private String mapId;

    private String deleteMapId;

}
