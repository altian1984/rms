package com.dao.resource.service;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author：wangrifeng
 * @date: 2020/6/16
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RandomParam implements Serializable {

    private static final long serialVersionUID = 1L;

    //放货位置
    private String putLocationId ;

    //取货位置
    private String fetchLocationId;

}
