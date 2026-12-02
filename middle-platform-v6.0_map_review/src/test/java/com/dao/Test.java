package com.dao;

import com.dao.task.TaskInteractiveDataService;
import com.dao.task.dto.VehicleTaskInteractiveDataDTO;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import java.time.LocalDateTime;

/**
 * @author wallen
 * @date 2023/11/2 17:33
 */
@RunWith(SpringRunner.class)
@SpringBootTest
public class Test {
    @Autowired
    private TaskInteractiveDataService taskInteractiveDataService;

    //@org.junit.Test
    public void test(){
        VehicleTaskInteractiveDataDTO interactiveDataDTO = new VehicleTaskInteractiveDataDTO();
        interactiveDataDTO.setVehicleCode("1");
        interactiveDataDTO.setSiteId(1);
        interactiveDataDTO.setVehicleType("aaa");
        interactiveDataDTO.setOrderId("testOrder-1");
        interactiveDataDTO.setMessageKind(1);
        interactiveDataDTO.setMessageType("GO");
        interactiveDataDTO.setInteractiveData("fasdhfkasdhfkd");
        interactiveDataDTO.setInteractiveContent("running");
        interactiveDataDTO.setRecordTime(LocalDateTime.now());
        taskInteractiveDataService.recordInteractiveData(interactiveDataDTO);
    }
}
