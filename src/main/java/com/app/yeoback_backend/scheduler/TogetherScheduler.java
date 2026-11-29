package com.app.yeoback_backend.scheduler;

import com.app.yeoback_backend.service.TogetherService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component /* 해석: 구성 요소(일반 직원), 기능: 이 클래스를 Bean 으로 등록 → 다른 곳에 주입됨 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class TogetherScheduler {
    private final TogetherService togetherService;

    @Scheduled(fixedDelay = 300000) /* 해석: 예약 실행, 기능: 정해진 간격마다 저절로 실행 (⚠️ @EnableScheduling 이 없어서 지금은 실행되지 않음) */ // 5분(300000ms)마다 실행 → 조용한 지 2시간~2시간 5분 사이에 끝남
    public void endFinished() {
        togetherService.endFinished();
    }
}