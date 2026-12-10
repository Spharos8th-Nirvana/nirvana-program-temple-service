package com.nirvana.programtemple.passport.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.passport.entity.UserPassport;

public interface UserPassportRepository extends JpaRepository<UserPassport, Long> {

	Optional<UserPassport> findByUserUuid(String userUuid);
}
