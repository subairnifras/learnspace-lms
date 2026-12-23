package com.learnspace.lms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class AssignmentClockConfig {
    @Bean
    public Clock assignmentClock() {
        return Clock.systemUTC();
    }
}
