package com.nirvana.programtemple.passport.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.passport.entity.StampTemplateReference;

public interface StampTemplateReferenceRepository extends JpaRepository<StampTemplateReference, String> {
}
