package com.dao.config;



import com.dao.common.log.RMSLogService;
import com.dao.interceptor.PassToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 页面提示接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/prompt")
public class PromptController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private PromptRepository promptRepository;


    /**
     *
     * 保存页面提示
     * @return
     * @throws Exception
     */
    @PassToken
    @RequestMapping(value = "/savePrompt", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Prompt> savePrompt(@RequestBody Prompt prompt) {
        Prompt result = promptRepository.save(prompt);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     *
     * 保存页面提示
     * @return
     * @throws Exception
     */
    @PassToken
    @RequestMapping(value = "/savePrompts", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Prompt>> savePrompt(@RequestBody List<Prompt> prompts) {
        List<Prompt> results = new ArrayList<>();
        if(!CollectionUtils.isEmpty(prompts)){
            for(Prompt prompt : prompts){
                Prompt result = promptRepository.save(prompt);
                results.add(result);
            }
        }
        return new ResponseEntity<>(results, HttpStatus.OK);
    }

    /**
     * 根据key查询页面提示
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getPromptBykey", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Prompt> getPromptBykey(@RequestParam String key){
        return new ResponseEntity<>(promptRepository.findById(key).orElse(null), HttpStatus.OK);
    }

    /**
     * 根据key查询页面提示
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getAllPrompt", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Prompt>> getPromptBykey(){
        return new ResponseEntity<>(promptRepository.findAll(), HttpStatus.OK);
    }

    /**
     * 根据id批量删除
     * @param keys
     * @return
     */
    @PassToken
    @RequestMapping(value = "/deletePromptByKeys", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteAllCustomTaskByIds(@RequestBody List<String> keys){
        if(!CollectionUtils.isEmpty(keys)){
            for(String key : keys){
                promptRepository.deleteById(key);
            }
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

}
