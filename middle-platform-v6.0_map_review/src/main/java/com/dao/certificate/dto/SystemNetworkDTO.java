package com.dao.certificate.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SystemNetworkDTO {
    /**
     * 名称
     */
    private String name;

    /**
     * 地址
     */
    private String address;

    /**
     * 接口最大传输单元
     */
    private String mtu;

    /**
     * 传输速度
     */
    private String speed;

    /**
     * ipv4地址
     */
    private String IPv4;

    /**
     * ipv6地址
     */
    private String IPv6;

}
