package com.dao.config;

import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


@Service
public class ActionConfigurationsService {

	@Autowired
	private CommonSiteMemoryManager commonSiteMemoryManager;

	@Autowired
	private ActionConfigurationsRepository actionConfigurationsRepository;

	//TODO 钱亮  实现，并提供controller 来管理配置 动作的参数。提供给页面使用

	/**
	 * 设置动作参数 并更新到内存
	 * @param actionConfigurationsEntity
	 */
	public void config(String code,ActionConfigurationsEntity actionConfigurationsEntity){
		if(actionConfigurationsEntity == null) return;
		Integer siteId = actionConfigurationsEntity.getSiteId();
		CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
		commonSiteMemory.saveActionConfigurations(code,actionConfigurationsEntity);
		//TODO 用index 到 site memory 去更新，并保存到数据库，
		actionConfigurationsRepository.save(actionConfigurationsEntity);
	}



}
