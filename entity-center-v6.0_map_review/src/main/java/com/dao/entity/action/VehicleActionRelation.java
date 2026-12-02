package com.dao.entity.action;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/3/21 3:46 PM
 */
@Data
public class VehicleActionRelation {

    Map<String, ActionLocation> relyOnActions; // 关联的动作 key-动作code，value-动作放置的位置

    List<String> needReRunActions; // 需要再次执行的动作 // 如货架旋转完城还要执行小车旋转

}
