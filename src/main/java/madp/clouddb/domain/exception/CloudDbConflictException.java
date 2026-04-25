package madp.clouddb.domain.exception;

import org.springframework.http.HttpStatus;

public class CloudDbConflictException extends CloudDbException {
    public CloudDbConflictException(String cloudDbId) {
        super("이미 존재하는 CloudDB 인스턴스입니다: " + cloudDbId, HttpStatus.CONFLICT);
    }
}
