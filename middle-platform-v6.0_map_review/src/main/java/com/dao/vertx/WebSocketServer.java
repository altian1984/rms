package com.dao.vertx;


import com.auth0.jwt.JWT;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.entity.UserType;
import com.dao.sso.repository.UserRepository;
import com.dao.util.PropertyUtil;
import com.dao.util.Util;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.ServerWebSocket;
import io.vertx.ext.web.Router;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;


@Component
@Slf4j
public class WebSocketServer extends AbstractVerticle {

    private Map<Integer,ServerWebSocket> serverWebSocketMap = new NullSafeConcurrentMap<>();

    public WebSocketServer(Vertx vertx){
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
        createSocket();
    }

    /**
     * 发送 json数据
     * @param jsonObj
     */
    public void sendToTopic(Integer siteId,String jsonObj){
        if(jsonObj != null && siteId != null){
            ServerWebSocket serverWebSocket = serverWebSocketMap.get(siteId);
            if(serverWebSocket != null && !serverWebSocket.isClosed()) {
                serverWebSocket.writeTextMessage(jsonObj+"\n");
            }else{
                serverWebSocketMap.remove(siteId);
            }
        }
    }

    private void createSocket(){
        // 创建 HTTP 服务器
        HttpServer server = vertx.createHttpServer();
        Router router = Router.router(vertx);
        router.route("/ws");

        server.webSocketHandler(ws->{

            //ws.accept();
            List<Map.Entry<String,String>> accept = ws.headers().entries();
            Integer siteId = null;
            String token = null;
            if(!CollectionUtils.isEmpty(accept)){
                for(Map.Entry<String,String> s : accept){
                    String key = s.getKey();
                    try {
                        if(key.equals("Authorization") || key.equals("token")){
                            token = s.getValue();
                            if (token != null) {
                                token = token.replaceFirst("Bearer", "").trim();
                            }
                        }
                        if(key.equals("siteId")){
                            siteId = Integer.parseInt(s.getValue());
                        }
                    }catch (Exception e){
                        e.printStackTrace();
                    }
                }
            }
            if(StringUtils.isEmpty(token) || siteId == null){
                //解析path
                String uri = ws.uri();
                if(!StringUtils.isEmpty(uri)){
                    UriComponents uriComponents = UriComponentsBuilder.fromUriString(uri).build();
                    Map<String, String> queryParams = uriComponents.getQueryParams().toSingleValueMap();
                    if(StringUtils.isEmpty(token)){
                        token = queryParams.get("token");
                    }
                    if(siteId == null){
                        String section = queryParams.get("siteId");
                        if(!StringUtils.isEmpty(section)){
                            try {
                                siteId = Integer.parseInt(section);
                            }catch (Exception e){
                                e.printStackTrace();
                            }
                        }
                    }
                }
            }
            ResultDTO resultDTO = checkUser(token,siteId);
            if(resultDTO.getCode().equals("0")){
                ws.accept();
                serverWebSocketMap.put(siteId,ws);
            }else{
                ws.close(Short.parseShort(resultDTO.getCode()),resultDTO.getMessage());
            }
        });

        // 启动服务器
        server.requestHandler(router).listen(8082, result -> {
            if (result.succeeded()) {
                System.out.println("WebSocket server started on ws://localhost:8080/ws");
            } else {
                System.out.println("Failed to launch server: " + result.cause());
            }
        });
    }

    public static void main(String[] args) {
        String url = "/ws?token=2131&siteId=1";

        // 解析 URL
        UriComponents uriComponents = UriComponentsBuilder.fromUriString(url).build();

        // 获取查询参数
        Map<String, String> queryParams = uriComponents.getQueryParams().toSingleValueMap();

        System.out.println(queryParams); // 输出 {param1=value1, param2=value2, param3=null}

    }

    /**
     * 校验socket用户权限
     * @param token
     * @return
     */
    private ResultDTO checkUser(String token,Integer siteId){
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("-1");
        try {
            if(siteId == null){
                resultDTO.setMessage("No section, please login again");
                return resultDTO;
            }
            if(token == null){
                resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.NO_TOKEN));
                return resultDTO;
            }
            String userId = JWT.decode(token).getAudience().get(0);
            com.dao.sso.entity.User user = userRepository.findUserById(userId);
            if (user == null){
                resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
                return resultDTO;
            }
            if (user.getDisable() != null && user.getDisable()) {
                resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.USER_IS_DISABLE));
                return resultDTO;
            }

            if (JWT.decode(token).getAudience().size() != 1){
                String appId = JWT.decode(token).getAudience().get(1);
                if (StringUtils.isEmpty(appId)){
                    appId = "default";
                }
                if (UserType.USER.equals(user.getUserType())){
                    if (!token.equals(user.getAppTokenMap().get(appId))){
                        resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
                        return resultDTO;
                    }
                }else if (UserType.APP.equals(user.getUserType())){
                    if (!token.equals(user.getToken())){
                        resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
                        return resultDTO;
                    }
                }
            }else{
                if (!token.equals(user.getToken())){
                    resultDTO.setMessage(PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
                    return resultDTO;
                }
            }
        } catch (Exception e) {
            resultDTO.setMessage(Util.getExceptionInfo(e));
            return resultDTO;
        }
        resultDTO.setCode("0");
        return resultDTO;
    }
}
