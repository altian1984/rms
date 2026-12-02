package com.dao.init;

import lombok.Data;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/05/06
 */
@Data
public class SomeThingNeedReload {
    /**
     * 需要重新加载的项
     */
    private List<String> needReloadThings;

    /**
     * 消息发送时间
     */
    private Long sendTime;
}
