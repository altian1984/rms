package com.dao.mapc.type;

public enum LaneOrder {

    ASCENDING("正序"), DESCENDING("倒序"), UNORDERED("未定序");

    private final String description;

    LaneOrder(String description) {
        this.description = description;
    }
    public String getDescription() {
        return description;
    }
}