package madp.clouddb.domain.infrastructure.client.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record InfraUpdateCloudDbRequestDto(
    @JsonProperty("container_name")
    String containerName,

    @JsonProperty("limits")
    LimitsDto limits,

    @JsonProperty("disk")
    DiskDto disk,

    @JsonProperty("replicas")
    Integer replicas
) {
    @Builder
    public record LimitsDto(
        @JsonProperty("cpu")
        String cpu,

        @JsonProperty("memory")
        String memory
    ) {}

    @Builder
    public record DiskDto(
        @JsonProperty("size")
        String size
    ) {}
}
