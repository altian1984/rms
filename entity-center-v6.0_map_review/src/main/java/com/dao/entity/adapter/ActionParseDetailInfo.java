package com.dao.entity.adapter;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/5/24 3:46 PM
 */
@NoArgsConstructor
@Data
public class ActionParseDetailInfo {

    private Integer code;
    private Integer finishCode;
    private Boolean isNormal;
    private Boolean hasParamType;
    private Boolean hasParams;
    private Boolean negativeParams;
    private Boolean convertParams;
    private Boolean multiplyParams;

}
