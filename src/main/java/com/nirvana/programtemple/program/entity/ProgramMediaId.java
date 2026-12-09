package com.nirvana.programtemple.program.entity;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

// programMedia 의 복합 키 (mediaUuid, programId). program 은 Program 의 id 타입
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ProgramMediaId implements Serializable {

	private String mediaUuid;

	private Long program;
}
