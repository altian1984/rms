package com.dao.init;


import com.dao.common.MQConstant;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.message.MessagePub;
import com.dao.util.JsonUtils;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/12/07
 */

@Component
@Scope(value = ConfigurableBeanFactory.SCOPE_PROTOTYPE)
@Data
@NoArgsConstructor
@Slf4j
public class SendChangeThread extends Thread {


    private RMSLogService rmsLogService;

    @Autowired
    void init(RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    private boolean stop = false;

    @Override
    public void run() {
        RouteChangeDTO mixVehicleRouteChangeDTO = commonSiteMemoryManager.getMixVehicleRouteChangeDTO();
        if (mixVehicleRouteChangeDTO == null) {
            rmsLogService.info(null,"内存为NULl,发送MixVehicleRouteChange的消息西那场结束");
            return;
        }
        rmsLogService.info(null, "开启发送MixVehicleRouteChange的消息线程");
        try {
            String message = JsonUtils.toJson(mixVehicleRouteChangeDTO);
            while (!stop) {
                int i = 0;
                i++;
                messagePub.sendString(message, MQConstant.MIX_ROBOT_ROUTE_CHANGING);
                rmsLogService.info(null,"发送MixVehicleRouteChange的消息:{}", message);
                //最多发送10000条,每500毫秒发送一次
                if (i >= 100) {
                    this.stop = true;
                }
                sleep(10000);
            }
        } catch (InterruptedException e) {
            this.stop = true;
            rmsLogService.info(null, "线程中断，关闭发送MixVehicleRouteChange的消息线程");
        } catch (Exception e) {
            this.stop = true;
            rmsLogService.error(null, e,"线程异常，关闭发送MixVehicleRouteChange的消息线程");
        }
        rmsLogService.info(null, "线程正常，关闭发送MixVehicleRouteChange的消息线程");
    }
}
