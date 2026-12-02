package com.dao.sso.service;

import com.dao.common.highavailable.HaServerChange;
import com.dao.common.highavailable.repository.HaServerChangeRepository;
import com.dao.sso.entity.ServerInfo;
import com.dao.sso.repository.ServerInfoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class ServerInfoService {

    @Value("${highAvailable}")
    private Boolean highAvailable;

    @Value("${currentUrl}")
    private String currentUrl;

    @Autowired
    private ServerInfoRepository serverInfoRepository;

    @Autowired
    private HaServerChangeRepository haServerChangeRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    /**
     * 保存当前服务器状态
     *
     * @param
     * @return
     */
    public ServerInfo saveServerInfo(Boolean lockSuccess, String name, String url) {
        if (null != highAvailable && highAvailable) {
            ServerInfo server = null;
            if (!StringUtils.isEmpty(name) && !StringUtils.isEmpty(url)) {
                Optional<ServerInfo> serverInfo = serverInfoRepository.findById(url);
                server = serverInfo.orElseGet(ServerInfo::new);
                server.setServerName(name);
                server.setCurrentUrl(url);
            }
            if (lockSuccess != null) {
                Optional<ServerInfo> serverInfo = serverInfoRepository.findById(currentUrl);
                server = serverInfo.orElseGet(ServerInfo::new);
                server.setLockSuccess(lockSuccess);
            }
            if (server != null) {
                if (server.getCurrentUrl() == null) {
                    server.setCurrentUrl(currentUrl);
                }
                server.setHighAvailable(highAvailable);
                server.setLastLockTime(System.currentTimeMillis());
                ServerInfo serverInfo = serverInfoRepository.save(server);
                List<ServerInfo> serverInfos = serverInfoRepository.findAll();
                if (!CollectionUtils.isEmpty(serverInfos) && server.isLockSuccess()) {
                    for (ServerInfo updateServerInfo : serverInfos) {
                        if (!server.getCurrentUrl().equals(updateServerInfo.getCurrentUrl())) {
                            updateServerInfo.setLockSuccess(false);
                            serverInfoRepository.save(updateServerInfo);
                        }
                    }
                }

                if (null != lockSuccess && lockSuccess) {
                    List<HaServerChange> haServerChanges = getHaServerChange();
                    boolean isNeedSave = false;
                    if (CollectionUtils.isEmpty(haServerChanges)) {
                        isNeedSave = true;
                    } else {
                        HaServerChange haServerChange = haServerChanges.get(0);
                        if (!server.getCurrentUrl().equals(haServerChange.getCurrentUrl())) {
                            isNeedSave = true;
                        }
                    }
                    if (isNeedSave) {
                        HaServerChange haServerChange = new HaServerChange();
                        haServerChange.setCurrentUrl(currentUrl);
                        haServerChange.setLockSuccess(lockSuccess);
                        haServerChangeRepository.save(haServerChange);
                    }
                }
                return serverInfo;
            }
        }
        return null;
    }

    /**
     * 查询当前服务器状态
     */
    public List<ServerInfo> getServerInfo() {
        return serverInfoRepository.findAll();
    }

    /**
     * 查询服务器切换历史
     */
    public List<HaServerChange> getHaServerChange() {
        Criteria criteria = new Criteria();
        Query query = Query.query(criteria);
        query.skip(0).limit(100).with(Sort.by(Sort.Direction.DESC, "lockTime"));
        List<HaServerChange> haServerChanges = mongoTemplate.find(query, HaServerChange.class);
        return haServerChanges;
    }
}
