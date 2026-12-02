package com.dao.dto.msg;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleLoginDTO extends VehicleBaseDTO {


    private long password;//登录密码
    private short hardwareVersion;//硬件版本
    //private short softVersion;//软件版本
    private long chuChangDate;//出厂日期
    private long leiJiShiChang;//累计时长
    private long zuiJinWeiXiuShiJian;//最近维修时间
    private int shengYuDianLiang;//剩余电量
    private Integer currentCellId;//地址码ID
    private Integer addressCodeInfoX;//地址码信息，X坐标，2字节有符号整数
    private Integer addressCodeInfoY;//地址码信息，Y坐标，2字节有符号整数
    private Integer currentDirection;//地址码信息，θ角度，为4字节单精度浮点型
    private short chongDianZhuangTai;//充电状态
    private int errorID;//故障ID
    private short xinHaoZhiLiang;//信号质量
    private int ruQinJianCeCeShu;//入侵检测次数
    private int coolReset;//冷复位次数
    private int hotReset;//热复位次数
    private boolean isSimulator = false;//是否为假vehicle
    //private String version;//主控版本
    private int pubDate;//发布日期
    private Byte batteryType;//电池类型
    private Short maxChargingCurrent;//最大充电电流
    private Integer logicId;
    private short status;//当前状态
    private String version;//软件版本
    private Map<String,String> goods;//货位
    /**
     * IP地址
     */
    private String ip;

    private long timeStamp;

    /**
     * 端口号
     */
    private String port;
    private Map<String,Object> others;
}
