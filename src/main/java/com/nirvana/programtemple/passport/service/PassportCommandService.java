package com.nirvana.programtemple.passport.service;

import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.repository.UserPassportRepository;

import lombok.RequiredArgsConstructor;

// 패스포트 생성. 처음 필요할 때 자동으로 만든다 (정책)
@Service
@RequiredArgsConstructor
public class PassportCommandService {

	private final UserPassportRepository passportRepository;

	// 없으면 만들고 있으면 그대로 돌려준다
	// 일부러 트랜잭션을 열지 않는다. 동시에 두 요청이 만들면 유니크 키(userUuid)에 걸린 쪽은 롤백되므로,
	// 같은 트랜잭션 안에서 다시 읽으면 실패한다. 저장은 리포지토리 트랜잭션으로 끝내고 다시 읽는다
	public UserPassport getOrCreate(UUID userUuid) {
		return passportRepository.findByUserUuid(userUuid.toString())
			.orElseGet(() -> create(userUuid));
	}

	private UserPassport create(UUID userUuid) {
		try {
			return passportRepository.saveAndFlush(UserPassport.of(userUuid));
		} catch (DataIntegrityViolationException e) {
			return passportRepository.findByUserUuid(userUuid.toString()).orElseThrow(() -> e);
		}
	}
}
