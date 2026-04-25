package madp.clouddb.domain.infrastructure.client.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.util.List;

@Builder
public record InfraCreateCloudDbRequestDto(
    @JsonProperty("containers")
    List<ContainerDto> containers,

    @JsonProperty("name")
    String name,

    @JsonProperty("namespace")
    String namespace,

    @JsonProperty("replicas")
    Integer replicas,

    @JsonProperty("type")
    String type
) {
    @Builder
    public record ContainerDto(
        @JsonProperty("disk")
        DiskDto disk,

        @JsonProperty("name")
        String name,

        @JsonProperty("resources")
        ResourcesDto resources
    ) {}

    @Builder
    public record DiskDto(
        @JsonProperty("size")
        String size
    ) {}

    @Builder
    public record ResourcesDto(
        @JsonProperty("limits")
        ResourceLimitDto limits,

        @JsonProperty("requests")
        ResourceLimitDto requests
    ) {}

    @Builder
    public record ResourceLimitDto(
        @JsonProperty("cpu")
        String cpu,

        @JsonProperty("memory")
        String memory
    ) {}
}
