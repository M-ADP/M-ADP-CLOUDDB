package madp.clouddb.domain.infrastructure.client.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record CloudDbUpdateResponseDto(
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

        @JsonProperty("replicas")
        Integer replicas,

        @JsonProperty("container_name")
        String containerName,

        @JsonProperty("resources")
        ResourcesDto resources,

        @JsonProperty("pvc")
        PvcDto pvc
    ) {}

    @Builder
    public record ResourcesDto(
        @JsonProperty("requests")
        ResourceLimitDto requests,

        @JsonProperty("limits")
        ResourceLimitDto limits
    ) {}

    @Builder
    public record ResourceLimitDto(
        @JsonProperty("cpu")
        String cpu,

        @JsonProperty("memory")
        String memory
    ) {}

    @Builder
    public record PvcDto(
        @JsonProperty("name")
        String name,

        @JsonProperty("size")
        String size,

        @JsonProperty("mount_path")
        String mountPath,

        @JsonProperty("storage_class")
        String storageClass,

        @JsonProperty("phase")
        String phase
    ) {}
}
