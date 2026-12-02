package com.dao.certificate.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SystemHardwareInfoDTO {

    /**
     * 制造商
     */
    private String manufacturer;

    /**
     * 型号
     */
    private String model;

    /**
     * 序列号
     */
    private String serialnumber;

    /**
     * 系统固件
     */
    private SystemFirmwareDTO firmware;

    /**
     * 主板
     */
    private SystemBaseboardDTO baseboard;

    /**
     * 处理器
     */
    private String processor;

    /**
     * 物理核心数
     */
    private Integer physicalProcessorCount;

    /**
     *CPU核数
     */
    private Integer logicalProcessorCount;

    /**
     * 处理器标识符
     */
    private String identifier;

    /**
     * 处理器Id
     */
    private String processorID;

    /**
     * 总内存
     */
    private String totalMemory;

    /**
     *可使用内存
     */
    private String availableMemory;

    /**
     * 已使用内存
     */
    private String usedMemory;

    /**
     *系统启动时间
     */
    private String processorUpdate;

    /**
     * cpu用户使用率
     */
    private String userProcessorRate;

    /**
     * cpu系统使用率
     */
    private String systemProcessorRate;

    /**
     *cpu空闲率
     */
    private String freeProcessorRate;

    /**
     * 进程数
     */
    private Integer  Processes;

    /**
     * 线程数
     */
    private Integer Threads;

    /**
     * 网络ip
     */
    private List<SystemNetworkDTO> systemNetworkDTOS;

    /**
     * 主机名
     */
    private String hostName;

    /**
     *域名
     */
    private String domainName;

    /**
     * DNS服务器
     */
    private String dnsService;

    /**
     * IPv4 默认网关
     */
    private String ipv4Gateway;

    /**
     * IPv6 默认网关
     */
    private String ipv6Gateway;

}
