package com.dao.program;

import com.dao.scene.custom.entity.CustomTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ProgramCustomTaskService {

    public CustomTask createCustomTask(CustomTask customTask) {

        return customTask;
    }
    public int add(int a, int b) {
        return a + b;
    }

    public String greet(String name) {
        return "Hello, " + name + "!";
    }
}
