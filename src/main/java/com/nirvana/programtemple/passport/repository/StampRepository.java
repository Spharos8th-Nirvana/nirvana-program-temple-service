package com.nirvana.programtemple.passport.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.passport.entity.Stamp;

public interface StampRepository extends JpaRepository<Stamp, Long> {

	// 최근에 받은 순. 사찰당 1개라 한 사람의 도장 수는 사찰 수를 넘지 않는다
	List<Stamp> findByUserUuidOrderByIssuedAtDesc(String userUuid);

	// 본인 도장만 찾는다 (정책: 이용자는 본인이 받은 도장만 본다)
	Optional<Stamp> findByUuidAndUserUuid(String uuid, String userUuid);

	long countByUserUuid(String userUuid);
}
