package com.dao.vertx;

import com.google.gson.Gson;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Vertx;
import io.vertx.ext.stomp.*;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class WebClientVerticle extends AbstractVerticle {

	private StompServerHandler handler;

	public final static Gson GSON = new Gson(); //TODO 使用Util方法

	public WebClientVerticle(Vertx vertx){
		DeploymentOptions deploymentOptions = new DeploymentOptions();
		deploymentOptions.setWorker(true);
		vertx.deployVerticle(this, deploymentOptions);
	}

	private WebClient webClient = null;

	/**
	 * 注意，这个方法，是保证 代码运行在 vertx的线程上（context），否则运行中会发生找不到context或者有并发问题
	 * @throws Exception
	 */
	@Override
	public void start() throws Exception {
		WebClientOptions options = new WebClientOptions().setMaxPoolSize(50)
//				.setReuseAddress(true).setReusePort(true)
				.setMaxWaitQueueSize(100000);
		webClient = WebClient.create(vertx,options);
	}

	public WebClient client(){
		return webClient;
	}
}
