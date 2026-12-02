package com.dao.plugin;



import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/**
 * 插件功能清单接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/plugin-program")
public class PluginProgramController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private PluginService pluginService;


    /**
     *
     * 保存插件功能
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/savePluginPrograms", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<PluginProgram>> savePluginPrograms(@RequestBody List<PluginProgram> pluginProgramList) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<PluginProgram> list = pluginService.savePluginPrograms(siteId,pluginProgramList);
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    /**
     *
     * 查询所有插件功能
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/findAllPluginPrograms", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<PluginProgram>> findAllPluginPrograms() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<PluginProgram> list = pluginService.getAllPluginPrograms(siteId);
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    /**
     *
     * 查询已有插件清单
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/getAllChoosePlugin", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Map<String,PluginProgram>>> getAllChoosePlugin() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(pluginService.getAllPluginProgram(siteId), HttpStatus.OK);
    }

}
