package com.dao.vertx;

import io.vertx.core.DeploymentOptions;
import io.vertx.core.Vertx;

/**
 * @author Jie.Tan
 * @date 2025/5/15 13:52
 */
public class TestPeriod {

    public static Vertx vertx = Vertx.vertx();

    public static void main(String[] args) {
        String key = "message";
        System.out.println(System.getProperty("user.home"));
        WorkerVerticle workerVerticle = new WorkerVerticle(key,10);
        DeploymentOptions deploymentOptions = new DeploymentOptions().setWorker(true);
        vertx.deployVerticle(workerVerticle, deploymentOptions);
        vertx.setPeriodic(10,f->{
            long time = System.currentTimeMillis();
            //System.out.println("开始推送消息:"+time);
            vertx.eventBus().publish(key,String.valueOf(time));
            //System.out.println("完成推送消息:"+time);
        });
        System.out.println("-----------------");
    }

}
