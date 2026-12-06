package com.nirvana.programtemple.temple.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;

import jakarta.persistence.LockModeType;

public interface BusinessApprovalRequestRepository extends JpaRepository<BusinessApprovalRequest, Long> {

	Optional<BusinessApprovalRequest> findByUuid(String uuid);

	// 관리자 두 명이 같은 신청을 동시에 처리하지 못하도록 행을 잠그고 읽는다
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM BusinessApprovalRequest r WHERE r.uuid = :uuid")
	Optional<BusinessApprovalRequest> findForReviewByUuid(@Param("uuid") String uuid);

	boolean existsByOperatorUuidAndStatus(String operatorUuid, ApprovalStatus status);

	boolean existsByRegistrationTypeAndRegistrationNumberAndStatus(RegistrationType registrationType,
		String registrationNumber, ApprovalStatus status);

	Optional<BusinessApprovalRequest> findFirstByOperatorUuidOrderByIdDesc(String operatorUuid);

	Optional<BusinessApprovalRequest> findFirstByOperatorUuidAndStatusOrderByIdDesc(String operatorUuid,
		ApprovalStatus status);

	Page<BusinessApprovalRequest> findByStatus(ApprovalStatus status, Pageable pageable);
}
