package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;
import java.util.List;

/**
 * @author wangrifeng
 * @description: 用户自定义环境
 * @date 2019-07-31 19:07
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Environment implements Serializable {


    private static final long serialVersionUID = -5033307085494153560L;

    /**
     * 主键
     */
    @Id
    private String id;

    /**
     * 用户id
     */
    private String userId;

    /**
     * 用户名
     */
    private String userName;

    /**
     * appId
     */
    private String appId;

    /**
     * app代号
     */
    private String appCode;

    /**
     * 环境名
     */
    private String envName;

    /**
     * 环境地址
     */
    private String envUrl;

    /**
     * 标记，0：代表不默认，1：默认
     */
    private String flag;

    /**
     * 附加信息
     */
    private List<AdditionalInfo> additionalInfos;
}
