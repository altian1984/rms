package com.dao.entity.action;

import com.dao.entity.common.MethodType;
import lombok.Data;

/**
 * @author Jie.Tan
 * @date 2022/4/29 4:59 PM
 */
@Data
public class BaseAction {
    String targetId;
    MethodType targetMethodType;
}
