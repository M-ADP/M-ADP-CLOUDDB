package madp.clouddb.domain.exception;

import org.springframework.http.HttpStatus;

public class CloudDbNotFoundException extends CloudDbException {
    public CloudDbNotFoundException(String cloudDbId) {
        super("CloudDB 인스턴스를 찾을 수 없습니다: " + cloudDbId, HttpStatus.NOT_FOUND);
    }
}
