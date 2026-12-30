package com.konkuk.propit.domain.emotion.service;

import com.konkuk.propit.domain.emotion.entity.Emotion;
import com.konkuk.propit.domain.emotion.repository.EmotionRepository;
import com.konkuk.propit.global.exception.BaseException;
import com.konkuk.propit.global.exception.code.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EmotionService {

    private static final int MAX_NAME_LENGTH = 255; // emotion.name 컬럼 길이

    private final EmotionRepository emotionRepository;

    /**
     * 태그 이름에 해당하는 감정을 입력 순서대로 돌려준다. 처음 쓰는 태그는 새로 등록한다.
     */
    @Transactional
    public List<Emotion> findOrCreateAll(List<String> tags) {

        List<String> names = normalize(tags);

        Map<String, Emotion> emotions = new HashMap<>();
        // 새 태그 여러 개를 서로 반대 순서로 넣는 요청끼리 데드락이 나지 않도록 이름순으로 처리한다
        for (String name : names.stream().sorted().toList()) {
            emotions.put(name, findOrCreate(name));
        }

        // DB가 대소문자를 구분하지 않아 "FOMO"와 "fomo"가 같은 감정일 수 있어서 한 번 더 중복을 뺀다
        Set<Long> seenIds = new HashSet<>();
        return names.stream()
                .map(emotions::get)
                .filter(emotion -> seenIds.add(emotion.getId()))
                .toList();
    }

    private Emotion findOrCreate(String name) {
        return emotionRepository.findByName(name)
                .orElseGet(() -> {
                    emotionRepository.insertIgnore(name);
                    return emotionRepository.findLatestByName(name)
                            .orElseThrow(() -> new BaseException(ErrorCode.EMOTION_NOT_FOUND));
                });
    }

    // "#확신#충동"처럼 붙여 쓴 태그는 나누고, 빈 태그와 중복은 뺀다
    private List<String> normalize(List<String> tags) {

        if (tags == null) {
            return List.of();
        }

        List<String> names = tags.stream()
                .filter(Objects::nonNull)
                .flatMap(tag -> Arrays.stream(tag.split("[#\\s]+")))
                .filter(name -> !name.isEmpty())
                .distinct()
                .toList();

        if (names.stream().anyMatch(name -> name.length() > MAX_NAME_LENGTH)) {
            throw new BaseException(ErrorCode.INVALID_INPUT);
        }

        return names;
    }
}
