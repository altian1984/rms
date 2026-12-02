package com.dao.entity.action;

import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.adapter.ActionTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "actionModelIndex", def = "{action : 1,actionName : 1}")
        })
@Document(collection = "DaoActionModel")
public class ActionModel implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    String actionCode;

    String actionName;

    VehicleAction vehicleAction;

    VehicleActionRelation vehicleActionRelation;

    //互斥的动作
    List<String> mutualExclusiveActionType;

    //mm/1
    Integer speed;

    List<ActionTime> actionTimes;

    boolean disable = false; // 不可用

    boolean hidden = false; // 隐藏
}
