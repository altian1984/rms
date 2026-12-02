package com.dao.webhook.entity;

import lombok.Data;

import java.util.Objects;

@Data
public class BindRelation {
    /**
     * 绑定的webhookId
     */
    private String bindId;

    /**
     * 传输方式
     */
    private MessageType type;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BindRelation that = (BindRelation) o;
        return Objects.equals(bindId, that.bindId) && type == that.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bindId, type);
    }
}
