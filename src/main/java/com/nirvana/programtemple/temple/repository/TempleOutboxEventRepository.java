package com.nirvana.programtemple.temple.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;

public interface TempleOutboxEventRepository extends JpaRepository<TempleOutboxEvent, Long> {
}
