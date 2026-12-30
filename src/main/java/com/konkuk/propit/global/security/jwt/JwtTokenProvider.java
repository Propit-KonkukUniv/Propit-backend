package com.konkuk.propit.global.security.jwt;

import com.konkuk.propit.global.exception.BaseException;
import com.konkuk.propit.global.exception.code.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.security.Key;
import java.util.Date;
import java.util.UUID;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider {

    private static final String TYPE_CLAIM = "type";
    private static final String ACCESS_TYPE = "access";
    private static final String REFRESH_TYPE = "refresh";

    @Value("${security.jwt.token.secret-key}")
    private String secretKey;

    @Value("${security.jwt.token.access-expire}")
    private long accessExpire;

    @Getter
    @Value("${security.jwt.token.refresh-expire}")
    private long refreshExpire;

    private Key key;

    @PostConstruct
    protected void init() {
        this.key = Keys.hmacShaKeyFor(secretKey.getBytes());
    }

    public String createAccessToken(Long userId) {
        return createToken(userId, ACCESS_TYPE, accessExpire);
    }

    public String createRefreshToken(Long userId) {
        return createToken(userId, REFRESH_TYPE, refreshExpire);
    }

    /** access token을 검증하고 유저 id를 꺼낸다. refresh token은 받지 않는다. */
    public Long getUserIdFromAccessToken(String token) {
        return parseUserId(token, ACCESS_TYPE);
    }

    /** refresh token을 검증하고 유저 id를 꺼낸다. access token은 받지 않는다. */
    public Long getUserIdFromRefreshToken(String token) {
        return parseUserId(token, REFRESH_TYPE);
    }

    private String createToken(Long userId, String type, long expire) {
        Date now = new Date();
        return Jwts.builder()
                // 같은 초에 다시 발급해도 이전 토큰과 달라지도록 한다
                .setId(UUID.randomUUID().toString())
                .setSubject(String.valueOf(userId))
                .claim(TYPE_CLAIM, type)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expire))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    private Long parseUserId(String token, String expectedType) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            if (!expectedType.equals(claims.get(TYPE_CLAIM))) {
                throw new BaseException(ErrorCode.INVALID_TOKEN);
            }
            return Long.parseLong(claims.getSubject());

        } catch (ExpiredJwtException e) {
            throw new BaseException(ErrorCode.EXPIRED_TOKEN);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BaseException(ErrorCode.INVALID_TOKEN);
        }
    }
}
