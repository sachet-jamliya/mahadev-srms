package com.mahadev.srms.workshop.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(WorkshopProperties.class)
class WorkshopConfig {
}
