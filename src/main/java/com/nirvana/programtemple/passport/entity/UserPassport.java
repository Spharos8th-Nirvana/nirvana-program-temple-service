package com.nirvana.programtemple.passport.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 사용자의 패스포트 (DDL userPassports). 사용자당 1개, 처음 필요할 때 만든다
@Entity
@Table(name = "userPassports", schema = "nirvana_passport")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserPassport {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String userUuid;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private UserPassport(String userUuid) {
		this.uuid = UUID.randomUUID().toString();
		this.userUuid = userUuid;
		this.createdAt = UtcDateTimes.now();
	}

	public static UserPassport of(UUID userUuid) {
		return new UserPassport(userUuid.toString());
	}
}
