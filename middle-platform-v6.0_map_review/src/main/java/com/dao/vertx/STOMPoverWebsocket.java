package com.dao.vertx;

import com.auth0.jwt.JWT;
import com.dao.memory.GlobalMemory;
import com.google.gson.Gson;
import com.dao.common.log.RMSLogService;
import com.dao.sso.entity.UserType;
import com.dao.sso.repository.UserRepository;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.ext.auth.User;
import io.vertx.ext.stomp.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@Slf4j
public class STOMPoverWebsocket extends AbstractVerticle {

	private StompServerHandler handler;

	public final static Gson GSON = new Gson(); //TODO 使用Util方法



	public STOMPoverWebsocket(Vertx vertx){
		DeploymentOptions deploymentOptions = new DeploymentOptions();
		deploymentOptions.setWorker(true);
		vertx.deployVerticle(this, deploymentOptions);
	}

	private RMSLogService rmsLogService;

	@Autowired
	void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}

	@Autowired
	private UserRepository userRepository;

	/**
	 * 注意，这个方法，是保证 代码运行在 vertx的线程上（context），否则运行中会发生找不到context或者有并发问题
	 * @throws Exception
	 */
	@Override
	public void start() throws Exception {
		createServer();

	}


	private void createServer(){


		//handler = StompServerHandler.create(vertx).authProvider((credentials,resultHandler)->{
		handler = new DefaultStompWithAuthHandler(vertx).authProvider((credentials,resultHandler)->{
			String token = credentials.getString("password");
			Boolean flag = this.checkUser(token);
			if(flag){ //TODO 认证token
				resultHandler.handle(Future.succeededFuture(User.fromToken(token)));
			}else{
				resultHandler.handle(Future.failedFuture("Token is incorrect!"));
			}
		});

		StompServer server = StompServer.create(vertx, new StompServerOptions()
				.setSecured(true) //检查token
				.setHost("localhost").setPort(8809) // Disable the TCP port, optional
				.setWebsocketBridge(true) // Enable the web socket support
				.setWebsocketPath("/ws")) // Configure the web socket path, /stomp by default
				.handler(handler);


//		server.listen();

		//TODO  做权限认证， 和SSL支持
		Future<HttpServer> http = vertx.createHttpServer(
				new HttpServerOptions().setWebSocketSubProtocols(Arrays.asList("v10.stomp", "v11.stomp"))
		)
				.webSocketHandler(server.webSocketHandler())
				.exceptionHandler(e->{
					rmsLogService.error(null, e, null);
				})
				.listen(8081);


//		//TODO  只是测试 直接通过服务段发送广播
//		vertx.setPeriodic(5000, id -> {
//			this.sendToTopic("test", new TestWebsocketPojo("wexiao","hello ha"));
//		});


	}


	/*
	//TODO  断线重连机制，理论不会，因为都在一个内存
		StompClient.create(vertx, new StompClientOptions().setHost("localhost").setPort(8809))
				.connect()
				.onSuccess(connection -> {
					System.out.println("connected");
					this.connection =connection;
					connection.connectionDroppedHandler(e->{
						System.out.println(e);
					}).subscribe("/topic/test", frame->{
						System.out.println(frame.getBodyAsString());
					});
				})
				.onFailure(err ->
						System.out.println(
								"Failed to connect to the STOMP server: " + err.toString()));
	 */

	/**
	 * 发送 json数据到 指定 topic, 要配合上面的 connection连接过程
	 * @param topic
	 * @param jsonObj
	 */
//	public void sendToTopicByClientMode(String topic,Object jsonObj){
//		if(connection!=null) {
//			//connection.send("/topic/"+topic, Buffer.buffer("json"));
//			connection.send("/topic/"+topic, Buffer.buffer(GSON.toJson(jsonObj)));
//
//		}
//	}

	/**
	 * 发送 json数据到 指定 topic
	 * @param topic
	 * @param jsonObj
	 */
	public void sendToTopic(String topic,Object jsonObj){
		String json = GSON.toJson(jsonObj);
		this.sendToTopic(topic,json);
	}

	/**
	 * 发送 json数据到 指定 topic
	 * @param topic
	 * @param jsonObj
	 */
	public void sendToTopic(String topic,String jsonObj){
		if(handler != null && topic != null) {
			String destStr =  "/topic/"+topic;
			final Destination dest = handler.getDestination(destStr);
			if(dest != null){
				dest.dispatch(null, new Frame().setDestination(destStr)
						.setCommand(Command.SEND)
						.setBody(Buffer.buffer(jsonObj)));
			}
		}
	}

	/**
	 * 校验socket用户权限
	 * @param token
	 * @return
	 */
	private Boolean checkUser(String token){
		try {
			String userId = JWT.decode(token).getAudience().get(0);
			if(userRepository == null){
				return false;
			}
			com.dao.sso.entity.User user = userRepository.findUserById(userId);
			if (user == null){
				rmsLogService.debug(null, "验证socket失败，user为空！");
				return false;
			}
			if (user.getDisable() != null && user.getDisable()) {
				rmsLogService.debug(null,"user已被禁用，验证失败");
				return false;
			}

			if (JWT.decode(token).getAudience().size() != 1 && !UserType.APP.equals(user.getUserType())){
				String appId = JWT.decode(token).getAudience().get(1);
				if (!token.equals(user.getAppTokenMap().get(appId))) {
					rmsLogService.debug(null,"token验证失败");
					return false;
				}
			}
		} catch (Exception e) {
			return false;
		}
		return true;
	}


}
