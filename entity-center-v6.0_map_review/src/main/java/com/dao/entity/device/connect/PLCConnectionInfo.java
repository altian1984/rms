package com.dao.entity.device.connect;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

@Document(collection = "DaoConnectionInfo")
@Data
public class PLCConnectionInfo extends BaseEntity {
    @Id
    private String id;
    private Integer siteId;
    private String code;
    private ConnectionType connectionType;//String connectionType; //连接方式 ModbusTCP-Master ModbusTCP-Slave,  TCP, UDP,等等，
    private String deviceAdapterType;//控制器关联 设备适配器
    boolean hasRegistered = false;
    boolean hasAddress = false; // 是否有内存地址
    @Transient
    private boolean updateFlag = false; //记录有更新
    private ConnectStatus connectStatus;//状态

    private Map<String,Object> params;//附加参数

    //modbus-tcp  tcp
    private String ip;
    private Integer port;
    private List<PLCAddress> operableAddress; //支持可操作的地址
    private List<List<PLCAddress>> sortAddressList;//根据可操作地址 来分段
    @Transient
    private List<PLCAddress> currentAddress; //前端读值

    //modbus-rtu
    private String commPortId = "COM1";//串口号
    private int baudRate = 9600;//波特率
    private int flowControlIn = 0;//入流控制
    private int flowControlOut = 0;//出流控制
    private int dataBits = 8;//数据位数
    private int stopBits = 1;//停止位
    private int parity = 0;//校验位

    //opc_ua  包含 ip port
    private String url;
    private String username;
    private String password;
    private String security;
//    private int nameSpaceIndex;
//    private String identifier;

    //http
    private String token;

    //tcp
    private String cs;  //服务器 或客户端
    private String verify;//校验方式 crc16等

    //s7
    private Integer rack; //机架
    private Integer slot; //插槽

}
