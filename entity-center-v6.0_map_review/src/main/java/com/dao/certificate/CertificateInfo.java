package com.dao.certificate;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;

import java.util.List;
import java.util.Map;

@Data
public class CertificateInfo extends BaseEntity {

    @Id
    private String licenseId;

    /**
     * 授权地址
     */
    private String certificateUrl;

    /**
     * 是否开发者
     */
    private Boolean isDeveloper;

    /**
     * 生效时间
     */
    private Long effectDay;

    //生成授权码包含的信息
    //申请授权的公司名
    private String companyName;

    //授权的类型
    private String type;

    //授权的截至时间
    private Long lastDay;

    /**
     * 验收时间
     */
    private String acceptanceDay;

    //质保的截至时间
    private Long warrantyLastDay;

    //授权的人
    private String authorizedBy;

    //授权的时间
    private Long authorizedTime;

    //是否高可用
    private Boolean isHighAvailable = false;

    //区域数量
    private Integer siteLimit;

    //车型数量限制信息
    private Map<String, VehicleLimitInfo> vehicleLimitInfoMap;

    //设备类型数量限制
    private Map<String, DeviceLimitInfo> deviceLimitInfoMap;

    //管理员最高类型
    private Integer adminType;

    //授权版本号
    private String version;

    //分级权限
    private List<SystemAuth> systemAuths;

    //区域限定
    private List<String> limitRegions;

    //语言限定
    private List<String> limitLanguages;

    //公共面板权限
    private List<String> featureRoles;

    //证书
    private List<String> certificate;

    //证书状态
    private CertificateStatus certificateStatus = CertificateStatus.NORMAL;

    //是否失效(证书删除状态)
    private Boolean isInvalid = false;

    /**
     * 启用状态
     * 启用的时候证书是正常状态
     */
    private Boolean startStatus = true;

    /**
     * 授权类型
     */
    private CertificateType certificateType;

    /**
     * 备注
     */
    private String remarks;

    /**
     * 离线模式（手机和电脑均不能访问外网）
     */
    private Boolean offlineModel = false;

    /**
     * 使用usb模式（usb模式加读取到usb数据不需要验证码）
     */
    private String usbDevice;

    private Boolean isSimulator = false;


    /**
     * 重启服务后申请验证applyOnReStart
     */
    private boolean applyOnReStart = true;

    private Map<String,Object> additional;
}
