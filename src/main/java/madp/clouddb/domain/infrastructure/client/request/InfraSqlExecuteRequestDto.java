package madp.clouddb.domain.infrastructure.client.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record InfraSqlExecuteRequestDto(
    @JsonProperty("sql")
    String sql,

    @JsonProperty("database")
    String database
) {
    public InfraSqlExecuteRequestDto {
        if (database == null) {
            database = "madp";
        }
    }
}
