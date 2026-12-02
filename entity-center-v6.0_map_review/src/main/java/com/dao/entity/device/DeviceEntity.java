package com.dao.entity.device;

import com.dao.entity.common.BaseEntity;
import com.dao.entity.device.connect.LocationType;
import io.vertx.core.net.NetSocket;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Document(collection = "DaoDevice")
@Data
public class DeviceEntity extends BaseEntity {

	@Id
	String id;
	String deviceCode;
	String deviceName;
	String deviceDescription;
	String deviceTypeCode;
//	DeviceCategory deviceCategory;//设备种类 用于统计不同类型的设备数量
	String deviceTypeConfigurationCode;
//	List<DeviceParameter> parameters;
//	List<ConnectionInfo> connectionInfos;//设备绑定的多个ip  可能一个io控制器口数量无法满足

	List<String> plcIds;//设备绑定的多个ip  可能一个io控制器口数量无法满足

//	List<DeviceAction> deviceActionList;//设备执行的动作;

	String deviceAdapterCode;
	String onlineStatus;
	int signalStrength;// 信号强度
	boolean hasRegistered;
	boolean isIgnored;// 忽略设备，告知适配器不去尝试连接，
	Integer siteId;
	Boolean isSimulator = false;

	Boolean needMonitor = false; //当前设备是否存在监听动作

	Map<String,String> configs;   //根据不同类型，使用不同参数，建立不同connection对象

	@Transient
	Map<String, Object> deviceStatusMap = new ConcurrentHashMap<>();//状态信息，只在内存更新 更新读取到的设备信息

	//todo 监听地址变化触发任务  页面显示

	@Transient
	Object TCP_Connection;// TODO 钱亮，这边只是占位，要替换成实际TCP对象

	private LocationType locationType;
	//绑定的地图设备code；
	private String deviceLocation;

	//分组 当前储位属于哪个分组(前端用)

	private List<String> groupNames;

	private boolean isEnabled = true; //是否启用 true启用

	private DeviceStatus deviceStatus = DeviceStatus.NORMAL;

	private DeviceStatus lastDeviceStatus;

	@Transient
	private boolean updateFlag = false; //记录有更新
//	@Transient
//	private TCPConnectionForRTU connection;
}
