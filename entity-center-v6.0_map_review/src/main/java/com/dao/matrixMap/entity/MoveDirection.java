package com.dao.matrixMap.entity;

public enum MoveDirection {

    FORWARD("forward"),

    BACKWARD("backward");

    private String code;

    MoveDirection(String code) {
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
