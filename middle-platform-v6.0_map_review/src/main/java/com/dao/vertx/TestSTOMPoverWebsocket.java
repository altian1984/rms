package com.dao.vertx;

import com.google.gson.Gson;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.ext.auth.User;
import io.vertx.ext.stomp.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@Slf4j
public class TestSTOMPoverWebsocket{

	private static StompServerHandler handler;

	public final static Gson GSON = new Gson(); //TODO 使用Util方法


	public static void main(String[] args) {
		createServer();
	}


	private static void createServer(){

		Vertx vertx = Vertx.vertx();
		//handler = StompServerHandler.create(vertx).authProvider((credentials,resultHandler)->{
		handler = new DefaultStompWithAuthHandler(vertx).authProvider((credentials,resultHandler)->{
			String token = credentials.getString("password");
			Boolean flag = true;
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
				.webSocketHandler(server.webSocketHandler()).exceptionHandler(e->{

				})
				.listen(8081);

		handler.receivedFrameHandler(sf->{
			StompServerConnection stompServerConnection = sf.connection();
			sendToTopic("/test","返回测试!",stompServerConnection);
		});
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
	public static void sendToTopic(String topic,String jsonObj,StompServerConnection stompServerConnection){
		if(handler != null && topic != null) {
			String destStr =  "/topic/"+topic;
			final Destination dest = handler.getDestination(destStr);
			if(dest != null){
				dest.dispatch(stompServerConnection, new Frame().setDestination(destStr)
						.setCommand(Command.SEND)
						.setBody(Buffer.buffer(jsonObj)));
			}
		}
	}


}
