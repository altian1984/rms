package com.dao.charger.entity;

public enum ChargeErrorCode {
    TYPE_1("1"),
    TYPE_2("2"),
    TYPE_5("5"),
    TYPE_6("6"),
    TYPE_7("7"),
    TYPE_OFFLINE("offline");
    private String code;

    ChargeErrorCode(String code){
        this.code = code;
    }

    public String getCode(){
        return this.code;
    }
}
