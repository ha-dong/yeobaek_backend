package com.app.yeoback_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // @Scheduled 작업 켜기 (TogetherScheduler 모임 자동 종료 · NoteScheduler 수첩 자동 저장)
public class YeobackBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(YeobackBackendApplication.class, args);
    }

}
