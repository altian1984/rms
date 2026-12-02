package com.dao.entity.path;

public enum Event {

    /**
     * "E":["SCAN", "11", "90"] --扫描点事件, 货架ID，货架的面
     */
    Event("E"),

    /**
     * 事件通知
     */
    Common("E5"),

    /**
     * 自定义step通知
     */
    Custom("EC"),

    ToteInfrared("E6"),

    /**
     * 批量锁
     */
    BatchLock("G0"),

    /**
     * 批量解锁
     */
    BatchUnLock("G1"),

    /**
     * 等待点
     */
    Wait("W"),

    /**
     * 不逗留点
     */
    NoLinger("X"),

    //虚拟点
    Virtual("V"),

    /**
     * 禁止停留点（小车需要直接锁住下一个点，直接开过去）
     */
    NoParking("X"),

    /**
     * 休息点
     */
    Rest("Rest"),

    /**
     * 通道入口锁
     */
    TunnelIn("TI"),

    /**
     * 通道出口锁
     */
    TunnelOut("TO"),

    /**
     * 通道中间解锁点
     */
    TunnelInUnLock("TIU"),

    /**
     * 智能避让点
     */
    AvoidCell("avoid"),

    /**
     *  暂停执行
     */
    Pause("N0"),

    /**
     * 是否显示货架
     */
    ShowPod("SP");

    private String code;

    Event(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String toString() {
        return this.code;
    }
}
