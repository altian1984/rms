package com.dao.dto.task.shuttle;

/**
 * @author Jie.Tan
 * @date 2023/3/30 3:47 PM
 */
public enum ShuttleTaskType {

    Shelve, // 上架
    Unshelve, // 下架
    ToConnect, // 去接驳位
    ToWait, // 去等待位
    Tally, // 理货
    Charge; // 充电

}
