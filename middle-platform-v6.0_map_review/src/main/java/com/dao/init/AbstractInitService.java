package com.dao.init;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AbstractInitService implements MemoryInitService{
    @Override
    public void initMemory() {

    }

    @Override
    public void initTranslation() {

    }

    @Override
    public void initThread(Integer siteId) {

    }

    @Override
    public void cloneMemory(Integer cloneSiteId, Integer targetSiteId) {

    }
}
