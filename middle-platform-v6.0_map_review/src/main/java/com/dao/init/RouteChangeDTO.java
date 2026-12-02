package com.dao.init;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * @author wangrifeng
 * @description: MixVehicle发生改变时消息
 * @date 2020/12/02
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class RouteChangeDTO {
    private String url;
    private Long createTime;
}
