package com.dao.matrixMap.entity;

public enum TunnelType {

    IN("IN"),

    OUT("OUT");

    private String code;

    TunnelType(String code) {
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
