package com.dao.vertx;

import com.dao.memory.GlobalMemory;
import com.dao.util.CpuUtil;
import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@ConditionalOnClass(Vertx.class)
//@EnableConfigurationProperties(VertxProperties.class)
public class VertxAutoConfiguration {

	// Let the Vertx user to handle instance closing.
	// This is done in particular for HTTP server which is closed by Spring Context after beans are destroyed.
	// Allowing Vertx bean to be destroyed by the context would block HTTP server from calling its close method.]
	@Bean(destroyMethod = "")
	public Vertx vertx() {
//		VertxOptions vertxOptions = properties.toVertxOptions();
//		vertxOptions.setWorkerPoolSize(CpuUtil.getVertxPoolSize());
		GlobalMemory.vertx.createSharedWorkerExecutor("dao",CpuUtil.getVertxPoolSize(),1000, TimeUnit.MILLISECONDS);
		return GlobalMemory.vertx;
	}
}
