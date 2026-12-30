package com.konkuk.propit.domain.tradelog.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.konkuk.propit.domain.tradelog.dto.request.CreateTradeLogRequest;
import com.konkuk.propit.domain.tradelog.repository.TradeImageRepository;
import com.konkuk.propit.domain.tradelog.repository.TradeLogRepository;
import com.konkuk.propit.domain.user.entity.User;
import com.konkuk.propit.domain.user.repository.UserRepository;
import com.konkuk.propit.global.security.principal.CustomUserDetails;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 엔티티가 아니라 Flyway 마이그레이션으로 만든 테이블에서 확인한다.
 * 엔티티로 테이블을 만들면 컬럼 이름이 마이그레이션과 달라도 드러나지 않는다.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:trade-log-delete;MODE=MySQL;NON_KEYWORDS=USER;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.flyway.enabled=true"
})
@ActiveProfiles("test")
class TradeLogDeleteTest {

    @Autowired private TradeLogService tradeLogService;
    @Autowired private UserRepository userRepository;
    @Autowired private TradeLogRepository tradeLogRepository;
    @Autowired private TradeImageRepository tradeImageRepository;

    @Test
    void 이미지가_있는_매매일지를_저장하고_삭제할_수_있다() {
        CustomUserDetails userDetails = new CustomUserDetails(userRepository.save(User.builder()
                .email("user@test.com")
                .password("password")
                .nickname("user")
                .build()).getId());
        tradeLogService.createTradeLog(userDetails, new CreateTradeLogRequest(
                LocalDate.now(), "삼성전자", "반도체", 70000L, 77000L, 10, 3, null, null, List.of("trade/1/a.png")
        ));
        assertThat(tradeImageRepository.count()).isEqualTo(1);

        Long tradeLogId = tradeLogService.getTradeLogs(userDetails).get(0).tradeLogId();
        tradeLogService.deleteTradeLog(userDetails, tradeLogId);

        assertThat(tradeLogRepository.count()).isZero();
        assertThat(tradeImageRepository.count()).isZero();
    }
}
