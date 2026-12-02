package com.dao.entity.adapter;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2024/2/27 10:00
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleCommand {

    String command; // 命令
    String name; // 显示名
    String icon;
    String description;
    List<VehicleCommandParam> params = new LinkedList<>();
    Map<String, String> conditions = new HashMap<>();
}
