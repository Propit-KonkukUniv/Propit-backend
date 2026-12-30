package com.konkuk.propit.domain.tradelog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * 매매 기록 생성(POST)과 수정(PUT)에 함께 쓴다. 수정도 전체 값을 받아 덮어쓰므로 규칙이 같다.
 */
public record TradeLogRequest(
        @NotNull(message = "매도일을 입력해 주세요.")
        @PastOrPresent(message = "매도일은 오늘 이후로 입력할 수 없습니다.")
        LocalDate sellDate,

        @NotBlank(message = "종목명을 입력해 주세요.")
        @Size(max = 255, message = "종목명은 255자까지 입력할 수 있습니다.")
        String stockName,

        @NotBlank(message = "업종명을 입력해 주세요.")
        @Size(max = 50, message = "업종명은 50자까지 입력할 수 있습니다.")
        String sectorName,

        @NotNull(message = "매수가를 입력해 주세요.")
        @Positive(message = "매수가는 0보다 커야 합니다.")
        Long buyPrice,

        @NotNull(message = "매도가를 입력해 주세요.")
        @Positive(message = "매도가는 0보다 커야 합니다.")
        Long sellPrice,

        @NotNull(message = "수량을 입력해 주세요.")
        @Positive(message = "수량은 0보다 커야 합니다.")
        Integer quantity,

        @NotNull(message = "보유 기간을 입력해 주세요.")
        @PositiveOrZero(message = "매수일은 매도일보다 늦을 수 없습니다.")
        Integer holdingDays,

        @Size(max = 5000, message = "매매 이유는 5000자까지 입력할 수 있습니다.")
        String reason,

        List<String> emotionTags,

        // 아직 생성할 때만 저장한다. 수정에서는 무시한다.
        List<String> s3Keys
) {
}
