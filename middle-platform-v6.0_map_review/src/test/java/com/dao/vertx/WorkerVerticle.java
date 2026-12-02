package com.dao.vertx;

import io.vertx.core.AbstractVerticle;

/**
 * @author Jie.Tan
 * @date 2025/5/15 13:52
 */
public class WorkerVerticle extends AbstractVerticle {

    String key;

    long delayTime;

    public WorkerVerticle(String key,long delayTime){
        this.key = key;
        this.delayTime = delayTime;
    }

    @Override
    public void start() throws Exception {
        super.start();
        //initPeriod();
        executeBlock();
    }

    @Override
    public void stop() throws Exception {
        super.stop();
    }

    public void initPeriod(){
        vertx.setPeriodic(10, id -> {
            doTask();
        });
    }

    public void executeBlock(){
        this.vertx.eventBus().localConsumer(key, message -> {
            Object body = message.body();
            if(body != null){
                long time = Long.parseLong(String.valueOf(body));
                if(System.currentTimeMillis() - time > 200){
                    System.out.println("该监听已超时:" + time);
                    return;
                }
            }

            long delay = delayTime;
            if(delay == 0){
                delay = 10;
            }
            if(System.currentTimeMillis() - lastTaskEndTime < delay){
                return;
            }
            doTask();

        });
    }

    private long lastTaskEndTime = 0;

    public void doTask(){

        long time = System.currentTimeMillis();
        if (time - this.lastTaskEndTime < 5) {
            System.out.println("上一个任务还没执行完，跳过本次任务, 触发时间:" + time);
            return;
        }

        System.out.println(time);

//        Thread thread = Thread.currentThread();
//        try {
//            thread.sleep(10_000);
//        }
//        catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }

        for (int j = 0; j < 10000; j++) {
            for (int k = 0; k < 10000; k++) {
                // 做一个随机计算
                double a = Math.random();
                double b = Math.random();
                double c = Math.random();
                double d = a + b + c;
            }
        }

        this.lastTaskEndTime = System.currentTimeMillis();

    }

}
