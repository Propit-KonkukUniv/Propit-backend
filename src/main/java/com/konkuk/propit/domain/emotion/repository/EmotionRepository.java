package com.konkuk.propit.domain.emotion.repository;

import com.konkuk.propit.domain.emotion.entity.Emotion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EmotionRepository extends JpaRepository<Emotion, Long> {

    Optional<Emotion> findByName(String name);

    // 이미 있는 이름이면 아무것도 하지 않는다.
    // save()로 넣으면 같은 태그가 동시에 등록될 때 유니크 제약 예외로 트랜잭션 전체가 롤백된다.
    @Modifying
    @Query(value = "insert ignore into emotion (name) values (:name)", nativeQuery = true)
    void insertIgnore(@Param("name") String name);

    // 방금 다른 트랜잭션이 커밋한 태그도 읽는다.
    // MySQL REPEATABLE READ에서 일반 조회는 트랜잭션 첫 조회 시점의 데이터만 보여준다.
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select e from Emotion e where e.name = :name")
    Optional<Emotion> findLatestByName(@Param("name") String name);
}
