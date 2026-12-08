package com.nirvana.programtemple.program.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.program.entity.ProgramOutboxEvent;

public interface ProgramOutboxEventRepository extends JpaRepository<ProgramOutboxEvent, Long> {
}
