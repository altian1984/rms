package com.dao.certificate.entity;

import lombok.Getter;
import lombok.Setter;

public enum SupportScene {
    CARRY("CARRY","搬运");

    @Getter
    @Setter
    private String code;
    @Getter
    @Setter
    private String name;

    SupportScene(String code, String name){
        this.code = code;
        this.name = name;
    }

}
