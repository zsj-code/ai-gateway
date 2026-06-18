package com.ai.gateway.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication(scanBasePackages = "com.ai.gateway")
@EnableDiscoveryClient
public class GatewayWorkerApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayWorkerApplication.class, args);
    }
}
