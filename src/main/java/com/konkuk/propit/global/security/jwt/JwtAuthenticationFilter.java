package com.konkuk.propit.global.security.jwt;

import com.konkuk.propit.global.exception.BaseException;
import com.konkuk.propit.global.security.principal.CustomUserDetails;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** 토큰을 쓸 수 없었던 이유. {@link JwtAuthenticationEntryPoint}가 응답에 담는다. */
    static final String ERROR_ATTRIBUTE = "jwtError";

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {

        String token = resolveToken(request);

        if (token != null) {
            try {
                authenticate(jwtTokenProvider.getUserIdFromAccessToken(token));
            } catch (BaseException e) {
                // 로그인이 필요 없는 요청까지 막지 않도록 여기서는 이유만 남기고 넘긴다
                request.setAttribute(ERROR_ATTRIBUTE, e.getErrorCode());
            }
        }

        chain.doFilter(request, response);
    }

    private void authenticate(Long userId) {
        CustomUserDetails userDetails = new CustomUserDetails(userId);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");

        if (bearer != null && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}
