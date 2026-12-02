package com.dao.dto.base.vda5050;

import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Dimension;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockAngle implements Serializable {

    private static final long serialVersionUID = 1L;

    //对应类型的唯一id
    String uniqueId;

    //小车/载具/工装
    String type;

    //到点角度
    Integer angle;

    //大小
    Dimension dimension;

    //目标角度
    Integer targetAngle;

    //到点锁格形状
    BoxType arriveBoxType;
}
