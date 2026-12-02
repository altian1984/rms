package com.dao.vertx;

import com.dao.common.log.RMSLogService;
import io.vertx.core.Vertx;
import io.vertx.ext.stomp.Frame;
import io.vertx.ext.stomp.Frames;
import io.vertx.ext.stomp.ServerFrame;
import io.vertx.ext.stomp.StompServerConnection;
import io.vertx.ext.stomp.impl.DefaultStompHandler;
import io.vertx.ext.stomp.utils.Headers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import static io.vertx.ext.stomp.Command.SUBSCRIBE;

@Slf4j
public class DefaultStompWithAuthHandler extends DefaultStompHandler {

	public DefaultStompWithAuthHandler(Vertx vertx){
		super(vertx);
	}

	private RMSLogService rmsLogService;

	@Autowired
	void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}

	@Override
	public void handle(ServerFrame serverFrame) {
		if (null == serverFrame) {
			rmsLogService.error(null, "DefaultStompWithAuthHandler serverFrame is null", null);
		}

		Frame frame = serverFrame.frame();
		StompServerConnection connection = serverFrame.connection();

		if (null == connection) {
			rmsLogService.error(null, "DefaultStompWithAuthHandler connection is null", null);
		}
        if( SUBSCRIBE.equals(frame.getCommand())){
	        //TODO 判断下siteId是否该用户有权限。没权限也要报说这个客户没哪个siteId的权限。

	        if(this.getUserBySession(connection.session())==null){
		        connection.write(Frames.createErrorFrame(
				        "Invalid subscription",
				        Headers.create(
						        frame.getHeaders()), "This connection has not pass the authentication. " +
						        "Please do connect with the correct passcode first!"));
		        connection.close();

				rmsLogService.error(null, "DefaultStompWithAuthHandler connection.close()", null);

		        return;
	        }
        }
		super.handle(serverFrame);



	}
}
