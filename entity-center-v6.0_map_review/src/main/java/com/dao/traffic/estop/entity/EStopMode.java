package com.dao.traffic.estop.entity;

public enum EStopMode {

    /**
     * 完成下发路径
     */
    VehiclePathFinished("VehiclePathFinished"),
//    /**
//     * 紧急停在最近二维码
//     */
//    NearestQRCode("NearestQRCode"),
//    /**
//     * 立即停止
//     */
//    ImmediateStop("Stop"),
    /**
     * 暂停锁格
     */
    LockPath("LockPath");


    private String code;

    EStopMode(String code) {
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
