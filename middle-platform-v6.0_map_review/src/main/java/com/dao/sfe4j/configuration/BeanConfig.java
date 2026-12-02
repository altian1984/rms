package com.dao.sfe4j.configuration;

import com.dao.sfe4j.service.FileExplorerService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfig {

    @Bean
    public FileExplorerService initFileExplorerService(Sfe4jConfiguration fileExplorerProperties) {
        FileExplorerService fileExplorerService = new FileExplorerService();
        fileExplorerService.setSfe4jConfiguration(fileExplorerProperties);
        return fileExplorerService;
    }
}
