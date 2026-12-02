package com.dao.scene.custom.entity;

import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.Map;

@Data
public class CustomExecuteSequence {

    private String code;

    private List<List<String>> sequenceCodes;

    LockTime confirmResourceTime;

    @Transient
    private boolean sorted = false;
}
