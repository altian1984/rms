package com.dao.init;

public interface MemoryInitService {

    void initMemory();

    void initTranslation();

    void initThread(Integer siteId);

    void cloneMemory(Integer cloneSiteId,Integer targetSiteId);
}
