package com.nirvana.programtemple.passport.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.passport.entity.ProcessedEvent;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {

	// 처음 보는 이벤트면 기록하고 1, 이미 기록된 이벤트면 0 을 돌려준다
	// 업무 반영과 같은 트랜잭션에서 불러야 "기록됐는데 반영 안 됨"이 생기지 않는다
	@Modifying
	@Query(value = """
		INSERT IGNORE INTO nirvana_passport.processedEvents (eventId, eventType, processedAt)
		VALUES (:eventId, :eventType, :processedAt)
		""", nativeQuery = true)
	int markProcessed(@Param("eventId") String eventId, @Param("eventType") String eventType,
		@Param("processedAt") LocalDateTime processedAt);
}
