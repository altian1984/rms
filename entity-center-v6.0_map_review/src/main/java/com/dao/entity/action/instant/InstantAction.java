package com.dao.entity.action.instant;

import com.dao.dto.base.vda5050.ActionParameter;
import com.dao.dto.base.vda5050.BlockingType;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.BaseAction;

import java.util.List;

/**
 * 即时动作
 * @author Jie.Tan
 * @date 2022/4/29 4:32 PM
 */
public class InstantAction extends BaseAction {

    ActionType type;
    String actionType;
    String actionId;
    String actionDescription;
    BlockingType blockingType;
    List<ActionParameter> actionParameters;

}
