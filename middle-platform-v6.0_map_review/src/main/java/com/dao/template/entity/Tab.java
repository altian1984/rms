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
@AllArgsConstructor
@NoArgsConstructor
public class Tab implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;

    private List<TabContent> tabContent;

    private Boolean isExpert = false;
}
