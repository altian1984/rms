package com.dao.vehicle.adapter;

import com.dao.entity.adapter.AdapterType;

/**
 * @author Jie.Tan
 * @date 2022/4/21 11:50 AM
 */

public interface AdapterInter {

    /**
     * // adapterType 都是adapter上报的信息
     * 适配器注册
     * @param adapterType
     */
    void registeredAdapter(AdapterType adapterType);



}
