package com.nirvana.programtemple.temple.entity;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

// templeMedia 의 복합키 (mediaUuid, templeId). 필드 이름은 TempleMedia 의 @Id 필드와 같아야 한다
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class TempleMediaId implements Serializable {

	private String mediaUuid;

	private Long templeId;
}
