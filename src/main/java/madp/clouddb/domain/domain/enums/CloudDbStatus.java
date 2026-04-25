package madp.clouddb.domain.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CloudDbStatus {
    PENDING,
    CREATING,
    RUNNING,
    UPDATING,
    DELETING,
    ERROR
}
