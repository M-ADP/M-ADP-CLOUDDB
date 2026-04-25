package madp.clouddb.domain.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CloudDbType {
    MYSQL("mysql");

    private final String value;
}
