package com.dao.dto.simulator.general.instantAction;

import com.dao.dto.simulator.general.common.GeneralAction;
import com.dao.dto.simulator.general.common.GeneralBase;
import lombok.Data;

import java.util.List;

/**
 * 实时动作
 *
 * @author wallen
 * @date 2022/11/21 17:55
 */
@Data
public class GeneralInstantAction extends GeneralBase {
    /**
     * 动作详情
     */
    private List<GeneralAction> actions;
}
