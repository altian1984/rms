package com.dao.program;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import javax.script.SimpleBindings;

import org.apache.poi.ss.formula.functions.T;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

@Service
public class  NashornService {

    public SimpleBindings bindings = new SimpleBindings();
//    public void runScript() throws ScriptException {
//        ScriptEngine engine = new ScriptEngineManager().getEngineByName("nashorn");
//        engine.eval("var Calculator = Java.loadType('com.example.demo.Calculator');");
//        engine.eval("var calc = new Calculator();");
//        engine.eval("print(calc.add(5, 3));"); // 输出结果: 8
//    }

    private ScriptEngine engine = new ScriptEngineManager().getEngineByName("nashorn");

    @Autowired
    private ApplicationContext context;

    public void runScript() throws ScriptException {
        ScriptEngine engine = new ScriptEngineManager().getEngineByName("nashorn");

        // 从 Spring ApplicationContext 中获取 GreetingService 的实例
        ProgramCustomTaskService customTaskService = context.getBean(ProgramCustomTaskService.class);

        // 创建绑定对象，并将 GreetingService bean 放入
        SimpleBindings bindings = new SimpleBindings();
        bindings.put("customTaskService", customTaskService);


        // 执行 JavaScript 代码，调用 Java bean 方法
        String script = "var result = customTaskService.greet('John'); print(result);";
        engine.eval(script, bindings); // 输出: Hello, John!
    }

    public void runScriptTest() throws ScriptException {
        ScriptEngine engine = new ScriptEngineManager().getEngineByName("nashorn");

        // 从 Spring ApplicationContext 中获取 GreetingService 的实例
        ProgramCustomTaskService customTaskService = context.getBean(ProgramCustomTaskService.class);

        // 创建绑定对象，并将 GreetingService bean 放入
        SimpleBindings bindings = new SimpleBindings();
        bindings.put("customTaskService", customTaskService);


        // 执行 JavaScript 代码，调用 Java bean 方法
        String script = "var result = customTaskService.greet('John'); print(result);";
        engine.eval(script, bindings); // 输出: Hello, John!
    }

    public void runScript(String name, Class<T> clazz, String script) throws ScriptException {
        bindings.put(name, clazz);
        // 执行 JavaScript 代码，调用 Java bean 方法
        engine.eval(script, bindings);
    }

    public SimpleBindings addBeanToNashorn(String name, Class<T> clazz) {
        bindings.put(name, clazz);
        return bindings;
    }

    public Object runScript(String script) throws ScriptException {
        // 执行 JavaScript 代码，调用 Java bean 方法
        return engine.eval(script, bindings);
    }

    public Object runScript(String script,SimpleBindings bindings) throws ScriptException {
        // 执行 JavaScript 代码，调用 Java bean 方法
        return engine.eval(script, bindings);
    }

}