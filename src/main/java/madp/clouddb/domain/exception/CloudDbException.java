package madp.clouddb.domain.exception;

import madp.clouddb.global.exception.MadpBusinessException;
import org.springframework.http.HttpStatus;

public class CloudDbException extends MadpBusinessException {
    public CloudDbException(String message, HttpStatus status) {
        super(message, status);
    }
}
