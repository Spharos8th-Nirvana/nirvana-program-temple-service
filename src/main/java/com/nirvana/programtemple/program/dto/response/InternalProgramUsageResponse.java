package com.nirvana.programtemple.program.dto.response;

// 사찰에 판매 중인 프로그램이 있는지. 사찰 상태 변경 전 확인용
public record InternalProgramUsageResponse(boolean hasOnSalePrograms) {
}
