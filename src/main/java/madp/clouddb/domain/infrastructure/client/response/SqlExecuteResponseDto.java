package madp.clouddb.domain.infrastructure.client.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.util.List;

@Builder
public record SqlExecuteResponseDto(
    @JsonProperty("message")
    String message,

    @JsonProperty("data")
    DataDto data
) {
    @Builder
    public record DataDto(
        @JsonProperty("columns")
        List<String> columns,

        @JsonProperty("rows")
        List<List<Object>> rows,

        @JsonProperty("affected_rows")
        Integer affectedRows,

        @JsonProperty("execution_time_ms")
        Long executionTimeMs
    ) {}
}
