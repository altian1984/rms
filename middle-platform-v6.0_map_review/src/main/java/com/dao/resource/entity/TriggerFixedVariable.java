package com.dao.resource.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Objects;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TriggerFixedVariable {
    /**
     * 任务步骤
     */
    private String taskType;
    /**
     * 需要替换的参数
     */
    private String field;

    /**
     * 替换参数的值
     */
    private List<String> value;

    private String type;

    /**
     *第几个action
     */
    private Integer index;

    /**
     * 任务步骤code
     */
    private String code;

    private List<AppointResource> resources;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TriggerFixedVariable that = (TriggerFixedVariable) o;
        return Objects.equals(taskType, that.taskType) && Objects.equals(field, that.field) && Objects.equals(index, that.index);
    }

    @Override
    public int hashCode() {
        return Objects.hash(taskType, field, index);
    }
}
