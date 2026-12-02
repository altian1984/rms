package com.dao.config;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;


@Document(collection = "DaoActionConfigurationsData")
@Data
@CompoundIndexes(
		{
				@CompoundIndex(name = "ActionConfigurationSearchIndexs", def = "{siteId : 1, index : 1 }")
		})
public class ActionConfigurationsEntity{

	//TODO  初始的时候 加载到内存 缓存起来

	@Id
	private String id; //用ID保证去重 siteId+"_"+index;

	private String index;//如何保证唯一??

	Map<String,String> keyValue; // 设备动作 附带配置信息 例如 write address 和参数

	private Integer siteId;

	private String DeviceTypeConfigurationCode;

	private String DeviceTypeCode;

}