package com.dao.template.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author：wangrifeng
 * @date: 2020/4/27
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Group implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;

    private String key;

    private String type;

    private String description;

    private boolean readonly;

    private boolean isRequired;

    private List<Item> items;

    private String params;

    private Object defaultValue;

    private Long maxNum;

    private Long minNum;

    private String format;

    private String formatMessage;

    private Integer labelCol;

    private Boolean isExpert = true;
}
