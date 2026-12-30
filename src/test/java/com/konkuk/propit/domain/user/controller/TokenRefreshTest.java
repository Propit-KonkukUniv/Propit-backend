package com.konkuk.propit.domain.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.konkuk.propit.global.security.jwt.JwtTokenProvider;
import com.konkuk.propit.global.security.redis.RedisRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TokenRefreshTest {

    @MockitoBean
    private RedisRepository redisRepository;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    @Value("${security.jwt.token.secret-key}")
    private String secretKey;

    @Test
    void 저장된_refresh_token을_보내면_새_토큰을_주고_저장된_값도_바꾼다() throws Exception {
        String oldToken = jwtTokenProvider.createRefreshToken(7L);
        given(redisRepository.get("RT:7")).willReturn(oldToken);

        refresh(oldToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());

        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        then(redisRepository).should().save(eq("RT:7"), saved.capture(), anyLong());
        assertThat(saved.getValue()).isNotEqualTo(oldToken);
    }

    @Test
    void 이미_교체된_refresh_token은_거절한다() throws Exception {
        String oldToken = jwtTokenProvider.createRefreshToken(7L);
        given(redisRepository.get("RT:7")).willReturn(jwtTokenProvider.createRefreshToken(7L));

        refresh(oldToken).andExpect(status().isUnauthorized());

        then(redisRepository).should(never()).save(any(), any(), anyLong());
    }

    @Test
    void 로그아웃한_뒤에는_재발급하지_않는다() throws Exception {
        given(redisRepository.get(anyString())).willReturn(null);

        refresh(jwtTokenProvider.createRefreshToken(7L)).andExpect(status().isUnauthorized());
    }

    @Test
    void access_token으로는_재발급할_수_없다() throws Exception {
        refresh(jwtTokenProvider.createAccessToken(7L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("유효하지 않은 토큰입니다."));
    }

    @Test
    void 만료된_access_token을_함께_보내도_재발급할_수_있다() throws Exception {
        String refreshToken = jwtTokenProvider.createRefreshToken(7L);
        given(redisRepository.get("RT:7")).willReturn(refreshToken);

        mockMvc.perform(post("/users/refresh")
                        .header("Authorization", "Bearer " + expiredAccessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void 인증에_실패하면_401과_이유를_알려준다() throws Exception {
        mockMvc.perform(get("/tradelogs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));

        mockMvc.perform(get("/tradelogs").header("Authorization", "Bearer " + expiredAccessToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("만료된 토큰입니다."));

        mockMvc.perform(get("/tradelogs").header("Authorization", "Bearer abc"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("유효하지 않은 토큰입니다."));
    }

    @Test
    void refresh_token으로는_다른_API를_쓸_수_없다() throws Exception {
        mockMvc.perform(get("/tradelogs")
                        .header("Authorization", "Bearer " + jwtTokenProvider.createRefreshToken(7L)))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/users/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    private String expiredAccessToken() {
        return Jwts.builder()
                .setSubject("7")
                .claim("type", "access")
                .setExpiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(Keys.hmacShaKeyFor(secretKey.getBytes()))
                .compact();
    }
}
