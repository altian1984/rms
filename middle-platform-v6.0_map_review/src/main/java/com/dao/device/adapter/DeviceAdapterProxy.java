package com.dao.device.adapter;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DeviceAdapterProxy {

	String proxyPort; //proxy在局域网的公开端口，对应Device需要的

	String proxyIP;//proxy在局域网的 地址

	String proxyNodeID;// proxy的辨识ID

	Integer signalStrength;//信号强度， 用心跳时间来判断 TODO 要实现心跳 带上IP，Nide等信息。

	LocalDateTime connectTime;//最近一次连上来的时间

	Boolean isMaster; // 是否是主的，多个proxy会连到 主的adpter，但是只有一个proxy会被使用

	Boolean isOnline; // 是否连着
}
