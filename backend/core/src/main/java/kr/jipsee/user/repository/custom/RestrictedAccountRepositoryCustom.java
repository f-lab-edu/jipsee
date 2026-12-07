package kr.jipsee.user.repository.custom;

import java.time.LocalDateTime;

public interface RestrictedAccountRepositoryCustom {

    /** 생성 시각이 기준 시각보다 이전인 행 삭제. 삭제한 행 수 반환 */
    long deleteCreatedBefore(LocalDateTime threshold);
}
