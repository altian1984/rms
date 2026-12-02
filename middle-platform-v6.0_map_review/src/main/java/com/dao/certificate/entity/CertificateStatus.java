package com.dao.certificate.entity;

import lombok.Getter;
import lombok.Setter;

public enum CertificateStatus {
    /**
     * 正常
     */
    NORMAL("NORMAL"),

    /**
     * 警告
     */
    WARNING("WARNING"),

    /**
     * 错误
     */
    ERROR("ERROR");

    @Getter
    @Setter
    private String name;

    CertificateStatus(String name){
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
