package madp.clouddb.domain.exception;

import org.springframework.http.HttpStatus;

public class SqlExecutionException extends CloudDbException {
    public SqlExecutionException(String reason) {
        super("SQL 실행 실패: " + reason, HttpStatus.BAD_GATEWAY);
    }
}
