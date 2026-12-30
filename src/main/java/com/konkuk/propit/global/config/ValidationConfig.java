package com.konkuk.propit.global.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.autoconfigure.validation.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ValidationConfig {

    // 서버 시간대가 UTC여도 한국 날짜로 "오늘"을 판단한다.
    // 그러지 않으면 한국 시간 오전 9시 전에는 오늘 매도한 기록이 미래 날짜로 거절된다.
    @Bean
    public ValidationConfigurationCustomizer koreanClockCustomizer() {
        return configuration -> configuration.clockProvider(() -> Clock.system(ZoneId.of("Asia/Seoul")));
    }
}
