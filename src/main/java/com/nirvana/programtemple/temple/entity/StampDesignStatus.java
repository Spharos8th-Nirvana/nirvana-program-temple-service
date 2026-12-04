package com.nirvana.programtemple.temple.entity;

// DDL stampTemplateVersions.status
// [임의] DRAFT 는 쓰지 않는다. 등록하면 바로 ACTIVE 가 되고, 교체되면 DISABLED 가 된다
public enum StampDesignStatus {
	DRAFT,
	ACTIVE,
	DISABLED
}
