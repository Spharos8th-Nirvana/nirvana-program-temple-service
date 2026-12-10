package com.nirvana.programtemple.temple.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.QueryHints;

import com.nirvana.programtemple.common.outbox.OutboxStatus;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

public interface TempleOutboxEventRepository extends JpaRepository<TempleOutboxEvent, Long> {

	// 보낼 시각이 된 이벤트를 id 순으로. 다른 발행기가 잠근 행은 건너뛴다 (SKIP LOCKED)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
	List<TempleOutboxEvent> findTop100ByStatusAndNextAttemptAtLessThanEqualOrderByIdAsc(OutboxStatus status,
		LocalDateTime now);
}
