package madp.clouddb.domain.exception;

import org.springframework.http.HttpStatus;

public class InvalidSqlException extends CloudDbException {
    public InvalidSqlException(String reason) {
        super("SQL 검증 실패: " + reason, HttpStatus.BAD_REQUEST);
    }
}
