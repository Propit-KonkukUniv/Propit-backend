package com.konkuk.propit.domain.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.konkuk.propit.global.security.jwt.JwtTokenProvider;
import com.konkuk.propit.global.security.redis.RedisRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LogoutTest {

    @MockitoBean
    private RedisRepository redisRepository;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    @Test
    void 로그아웃하면_저장된_refresh_token을_지운다() throws Exception {
        String accessToken = jwtTokenProvider.createAccessToken(7L);

        mockMvc.perform(post("/users/logout").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        then(redisRepository).should().delete("RT:7");
    }

    @Test
    void 토큰_없이는_로그아웃할_수_없다() throws Exception {
        mockMvc.perform(post("/users/logout"))
                .andExpect(status().isUnauthorized());

        then(redisRepository).should(never()).delete(any());
    }
}
