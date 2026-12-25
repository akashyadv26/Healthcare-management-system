package com.openhcms;

import com.openhcms.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class OpenHcmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpenHcmsApplication.class, args);
    }
}
