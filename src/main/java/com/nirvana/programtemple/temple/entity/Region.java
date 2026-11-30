package com.nirvana.programtemple.temple.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "regions", schema = "nirvana_temple")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Region {

	@Id
	@Column(length = 20)
	private String code;

	@Column(length = 50)
	private String name;

	private Integer sortOrder;

	private Boolean active;
}
