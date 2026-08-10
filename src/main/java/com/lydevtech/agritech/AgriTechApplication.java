package com.lydevtech.agritech;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(SubsidyPolicyProperties.class)
public class AgriTechApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgriTechApplication.class, args);
    }

}
