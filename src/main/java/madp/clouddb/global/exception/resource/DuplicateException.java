package madp.clouddb.global.exception.resource;

import madp.clouddb.global.exception.MadpBusinessException;
import org.springframework.http.HttpStatus;

public class DuplicateException extends MadpBusinessException {
    public DuplicateException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
