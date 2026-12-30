package com.konkuk.propit.domain.emotion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.konkuk.propit.domain.emotion.entity.Emotion;
import com.konkuk.propit.domain.emotion.repository.EmotionRepository;
import com.konkuk.propit.domain.tradelog.dto.request.CreateTradeLogRequest;
import com.konkuk.propit.domain.tradelog.dto.request.UpdateTradeLogRequest;
import com.konkuk.propit.domain.tradelog.repository.TradeLogRepository;
import com.konkuk.propit.domain.tradelog.service.TradeLogService;
import com.konkuk.propit.domain.user.entity.User;
import com.konkuk.propit.domain.user.repository.UserRepository;
import com.konkuk.propit.global.exception.BaseException;
import com.konkuk.propit.global.exception.code.ErrorCode;
import com.konkuk.propit.global.security.principal.CustomUserDetails;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 매매일지를 저장·수정할 때 감정 태그가 등록되는 과정을 확인한다.
 */
@SpringBootTest(properties = {
        // insert ignore를 쓰려면 MySQL 모드가 필요하다
        "spring.datasource.url=jdbc:h2:mem:emotion-tag;MODE=MySQL;NON_KEYWORDS=USER"
})
@ActiveProfiles("test")
class EmotionTagTest {

    @Autowired private TradeLogService tradeLogService;
    @Autowired private UserRepository userRepository;
    @Autowired private EmotionRepository emotionRepository;
    @Autowired private TradeLogRepository tradeLogRepository;

    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        userDetails = createUser("user");
    }

    @AfterEach
    void tearDown() {
        tradeLogRepository.deleteAll();
        userRepository.deleteAll();
        emotionRepository.deleteAll();
    }

    @Test
    void 처음_쓰는_태그도_저장된다() {
        create(userDetails, List.of("확신", "충동"));

        assertThat(savedTags(userDetails)).containsExactly("확신", "충동");
    }

    @Test
    void 이미_있는_태그는_새로_만들지_않는다() {
        emotionRepository.save(Emotion.builder().name("확신").build());

        create(userDetails, List.of("확신"));

        assertThat(savedTags(userDetails)).containsExactly("확신");
        assertThat(emotionRepository.count()).isEqualTo(1);
    }

    @Test
    void 붙여_쓴_태그는_나누고_빈_태그와_중복은_뺀다() {
        create(userDetails, List.of("#확신#충동", " ", "확신"));

        assertThat(savedTags(userDetails)).containsExactly("확신", "충동");
    }

    @Test
    void 수정할_때_처음_쓰는_태그도_저장된다() {
        create(userDetails, List.of("확신"));
        Long tradeLogId = tradeLogService.getTradeLogs(userDetails).get(0).tradeLogId();

        tradeLogService.updateTradeLog(userDetails, tradeLogId, new UpdateTradeLogRequest(
                LocalDate.now(), "삼성전자", "반도체", 70000L, 77000L, 10, 3, null, List.of("후회")
        ));

        assertThat(savedTags(userDetails)).containsExactly("후회");
    }

    @Test
    void 너무_긴_태그는_INVALID_INPUT_예외가_난다() {
        assertThatThrownBy(() -> create(userDetails, List.of("가".repeat(256))))
                .isInstanceOf(BaseException.class)
                .extracting(e -> ((BaseException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    void 여러_유저가_같은_새_태그를_동시에_써도_모두_저장된다() throws Exception {
        int userCount = 8;
        List<CustomUserDetails> users = new ArrayList<>();
        for (int i = 0; i < userCount; i++) {
            users.add(createUser("user" + i));
        }

        ExecutorService executor = Executors.newFixedThreadPool(userCount);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < userCount; i++) {
                CustomUserDetails user = users.get(i);
                // 절반은 반대 순서로 보낸다
                List<String> tags = i % 2 == 0 ? List.of("불안", "기대") : List.of("기대", "불안");
                futures.add(executor.submit(() -> {
                    start.await();
                    create(user, tags);
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(emotionRepository.count()).isEqualTo(2);
        for (CustomUserDetails user : users) {
            assertThat(savedTags(user)).containsExactlyInAnyOrder("불안", "기대");
        }
    }

    private CustomUserDetails createUser(String name) {
        return new CustomUserDetails(userRepository.save(User.builder()
                .email(name + "@test.com")
                .password("password")
                .nickname(name)
                .build()).getId());
    }

    private void create(CustomUserDetails user, List<String> tags) {
        tradeLogService.createTradeLog(user, new CreateTradeLogRequest(
                LocalDate.now(), "삼성전자", "반도체", 70000L, 77000L, 10, 3, null, tags, null
        ));
    }

    private List<String> savedTags(CustomUserDetails user) {
        Long tradeLogId = tradeLogService.getTradeLogs(user).get(0).tradeLogId();
        return tradeLogService.getTradeLogDetail(user, tradeLogId).emotionTags();
    }
}
