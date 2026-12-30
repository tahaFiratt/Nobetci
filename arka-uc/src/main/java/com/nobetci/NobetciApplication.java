package com.nobetci;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
@EnableJpaRepositories(considerNestedRepositories = true) // depolar Depolar arayüzünün içinde
@EnableConfigurationProperties(Ayarlar.class)
public class NobetciApplication {
    public static void main(String[] args) {
        SpringApplication.run(NobetciApplication.class, args);
    }
}
