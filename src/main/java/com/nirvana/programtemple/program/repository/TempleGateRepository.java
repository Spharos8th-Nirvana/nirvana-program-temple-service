package com.nirvana.programtemple.program.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.program.entity.TempleGate;

import jakarta.persistence.LockModeType;

public interface TempleGateRepository extends JpaRepository<TempleGate, String> {

	// 같은 사찰의 회차 개설을 한 줄로 세우는 잠금 (SELECT ... FOR UPDATE). 트랜잭션이 끝날 때 풀린다
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT g FROM TempleGate g WHERE g.templeUuid = :templeUuid")
	Optional<TempleGate> findForUpdate(@Param("templeUuid") String templeUuid);
}
