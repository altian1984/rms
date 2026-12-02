package com.dao.certificate.dto;

import com.dao.certificate.entity.CertificateStatus;
import lombok.Data;
import org.springframework.data.annotation.Id;

import java.util.List;

@Data
public class SystemInfoDTO {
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

    //申请授权码提供的信息
    //随机生成一个序列号
//    private String applyNo;
//
//    //电脑硬件信息
//    private List<SystemHardwareDTO> systemHardwares;
//
//    //申请码
//    private String applyToken;

    //生成授权码包含的信息
    //申请授权的公司名
    private String companyName;

    //授权的类型
    private String type;

    //授权的截至时间
    private Long lastDay;

    //授权的公司
    private String authorizedCompany;

    //授权的人
    private String authorizedBy;

    //授权号
    //private String authorizedNo;

    //授权的时间
    private Long authorizedTime;

    //虚拟车数量
    private Integer virtualVehicleLimit = 1;

    //真车数量
    private Integer realVehicleLimit = 2;

    //虚拟车+真车总数量
    private Integer totalVehicleLimit = 3;

    //是否高可用
    private Boolean isHighAvailable = false;

    //区域数量
    private Integer siteLimit = 1;

    //地图数量
    private Integer mapLimit = 2;

    //单地图逻辑区数量
    private Integer logicPerMapLimit = 2;

    //单逻辑区路线数量
    private Integer scopePerLogicLimit = 2;

    //每个逻辑区最多支持点位数量
    private Integer cellsPerLogicLimit = 500;

    //pda数量
    private Integer PDALimit;

    //电梯数量
    private Integer elevatorLimit;

    //自动门数量
    private Integer automaticDoorLimit;

    //其他设备数量
    private Integer otherEquipmentLimit;

    //管理员最高类型
    private Integer adminType;

    //场景支持（数组） ['latent','tote','sorter']
    private List<String> supportVehicleScenes;

    //授权版本号
    private String version;

    //权限树
    private List<String> roles;

    //分级权限
    private List<SystemAuth> systemAuths;

    //公共面板权限
    private List<String> featureRoles;

    //证书状态
    private CertificateStatus certificateStatus = CertificateStatus.NORMAL;

    //是否失效
    private Boolean isInvalid = false;

    /**
     * 离线模式（手机和电脑均不能访问外网）
     */
    private Boolean offlineModel;
    /**
     * 使用usb模式（usb模式加读取到usb数据不需要验证码）
     */
    private String usbDevice;

    private String certificateType;

    private Boolean isSimulator = false;
    /**
     * 验收时间
     */
    private String acceptanceDay;

    /**
     * 重启服务后申请验证applyOnReStart
     */
    private boolean applyOnReStart = true;
}
