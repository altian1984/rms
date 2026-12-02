package com.dao.vehicle.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.error.ErrorLevel;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Created by Theo Zhang on 2019/2/12.
 */
@Data
@Document(collection = "DaoVehicleErrorRecord")
@NoArgsConstructor
@AllArgsConstructor
@CompoundIndexes(
		{
				@CompoundIndex(name = "searchIndexs", def = "{siteId : 1, vehicleCode : 1 }"),
				@CompoundIndex(name = "vehicleErrorRecordBackUpIndexs", def = "{siteId : 1, updateTime : 1 }")
		})
public class VehicleErrorRecord {

	@Id
	private String id;//主键

	private Integer siteId;//区域id

	private String vehicleCode;//小车id

	private String vehicleType;//小车id

	private String vehicleModel;

	private String vehicleTypeName;

	private String errorName;//错误名称

	private String errorContent;//错误内容

	@Indexed(name="taskId")
	private String taskId;//任务id

	private Integer step;//执行步骤

	private String errorCode;//错误码

	private Integer errorStatus;//故障状态，0x00:未解除，0x01:已解除

	private Map<String,String> errorData;

	private VehicleErrorType vehicleErrorType;//小车错误类型，分软件错误和硬件错误

	private Integer count = 1;//重复错误次数

	private LocalDateTime solvedTime;//解除时间

	private String locationId; //错误发生点位

	/**
	 * 错误级别
	 */
	private ErrorLevel level;

	private Object[] detailParams;

	@JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
	private LocalDateTime createTime = LocalDateTime.now();//创建时间

	@JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
	@Indexed(name="timeDesc",direction =  IndexDirection.DESCENDING)
	private LocalDateTime updateTime = LocalDateTime.now();//修改时间

	/**
	 * 创建用户名
	 */
	private String createdByUser = UserThreadLocalManager.getUserName();

	/**
	 * 修改用户名
	 */
	private String updatedByUser;


}
