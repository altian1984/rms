package com.dao.certificate.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;

import java.util.Objects;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EncryptionInfo {
    /**
     * 授权的信息
     */
    @Id
    private String licenseId;

    //mac地址
    private String macAddress;

    //电脑序列号
    @Transient
    private String serialnumber;

    //cpu标识符
    @Transient
    private String identifier;

    //cpu处理器ID
    @Transient
    private String processorId;

    /**
     * 启动次数
     */
    private Integer startUpTimes = 1;

    /**
     * 启动码
     */
    @Transient
    private Integer startUpCode;

    /**
     * 验证次数
     */
    private Integer checkTimes = 0;

    /**
     * 数据库藏的加密授权index
     */
    private String index;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EncryptionInfo that = (EncryptionInfo) o;
        return Objects.equals(macAddress, that.macAddress) && Objects.equals(serialnumber, that.serialnumber) && Objects.equals(identifier, that.identifier) && Objects.equals(processorId, that.processorId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(macAddress, serialnumber, identifier, processorId);
    }
}
