package com.app.yeoback_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication /* 해석: 스프링 부트 시작점, 기능: 자동 설정 + 이 폴더 아래 Bean(직원) 찾기 + 설정 클래스를 한 번에 켬 */
public class YeobackBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(YeobackBackendApplication.class, args);
    }

}
