package com.konkuk.propit.global.exception;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.konkuk.propit.domain.tradelog.service.TradeLogService;
import com.konkuk.propit.domain.user.service.UserService;
import com.konkuk.propit.global.security.jwt.JwtTokenProvider;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InputValidationTest {

    @MockitoBean private TradeLogService tradeLogService;
    @MockitoBean private UserService userService;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    @ParameterizedTest
    @CsvSource({
            "quantity, -5, 수량은 0보다 커야 합니다.",
            "quantity, 0, 수량은 0보다 커야 합니다.",
            "buyPrice, 0, 매수가는 0보다 커야 합니다.",
            "sellPrice, 99999999999, 매도가가 너무 큽니다.",
            "holdingDays, -1, 매수일은 매도일보다 늦을 수 없습니다.",
            "sellDate, 2999-01-01, 매도일은 오늘 이후로 입력할 수 없습니다.",
            "stockName, ' ', 종목명을 입력해 주세요.",
            "sectorName, , 업종명을 입력해 주세요.",
            "sellDate, 어제, 잘못된 요청입니다."
    })
    void 잘못된_매매_기록은_이유와_함께_거절한다(String field, String value, String message) throws Exception {
        Map<String, Object> body = validTradeLog();
        body.put(field, value);

        send(post("/tradelogs"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));
        send(put("/tradelogs/1"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));

        then(tradeLogService).should(never()).createTradeLog(any(), any());
        then(tradeLogService).should(never()).updateTradeLog(any(), any(), any());
    }

    @Test
    void 한국_날짜로_오늘_매도한_기록은_받는다() throws Exception {
        send(post("/tradelogs"), validTradeLog()).andExpect(status().isOk());
        send(put("/tradelogs/1"), validTradeLog()).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "abcdefgh", "12345678", "abc 12345", "비밀번호1234a"})
    void 규칙에_맞지_않는_비밀번호로는_가입할_수_없다(String password) throws Exception {
        signup("a@test.com", password)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("비밀번호는 영문과 숫자를 포함해 8~64자로 입력해 주세요."));

        then(userService).should(never()).signup(any());
    }

    @Test
    void 이메일_형식이_틀리면_가입할_수_없고_맞으면_가입된다() throws Exception {
        signup("abc", "abcd1234")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이메일 형식이 올바르지 않습니다."));

        signup("a@test.com", "abcd1234!").andExpect(status().isCreated());
    }

    private ResultActions signup(String email, String password) throws Exception {
        return send(post("/users/signup"), Map.of("email", email, "password", password, "nickname", "쥬니"));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mockMvc.perform(request
                .header("Authorization", "Bearer " + jwtTokenProvider.createAccessToken(7L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private Map<String, Object> validTradeLog() {
        Map<String, Object> body = new HashMap<>();
        body.put("sellDate", LocalDate.now(ZoneId.of("Asia/Seoul")).toString());
        body.put("stockName", "삼성전자");
        body.put("sectorName", "반도체");
        body.put("buyPrice", 70000);
        body.put("sellPrice", 71000);
        body.put("quantity", 3);
        body.put("holdingDays", 0);
        body.put("reason", "이유");
        body.put("emotionTags", List.of("확신"));
        return body;
    }
}
