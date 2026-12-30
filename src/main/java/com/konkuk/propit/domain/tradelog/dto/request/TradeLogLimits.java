package com.konkuk.propit.domain.tradelog.dto.request;

/**
 * 매매 기록에 넣을 수 있는 최댓값. 둘을 곱해도 long 범위를 넘지 않아 손익 계산이 깨지지 않는다.
 */
final class TradeLogLimits {

    static final long MAX_PRICE = 10_000_000_000L;   // 1주당 100억 원
    static final int MAX_QUANTITY = 100_000_000;     // 1억 주

    private TradeLogLimits() {
    }
}
