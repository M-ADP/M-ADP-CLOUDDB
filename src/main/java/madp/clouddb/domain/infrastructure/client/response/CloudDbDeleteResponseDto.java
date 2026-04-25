package madp.clouddb.domain.infrastructure.client.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record CloudDbDeleteResponseDto(
    @JsonProperty("message")
    String message,

    @JsonProperty("data")
    DataDto data
) {
    @Builder
    public record DataDto(
        @JsonProperty("name")
        String name,

        @JsonProperty("namespace")
        String namespace,

        @JsonProperty("deleted")
        Boolean deleted
    ) {}
}
