package madp.clouddb.domain.infrastructure.client.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
public record CloudDbCreateResponseDto(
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

        @JsonProperty("containers")
        List<ContainerDto> containers,

        @JsonProperty("pvcs")
        List<PvcDto> pvcs,

        @JsonProperty("labels")
        Map<String, String> labels,

        @JsonProperty("status")
        StatusDto status
    ) {}

    @Builder
    public record ContainerDto(
        @JsonProperty("name")
        String name,

        @JsonProperty("image")
        String image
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

    @Builder
    public record StatusDto(
        @JsonProperty("replicas")
        Integer replicas,

        @JsonProperty("ready_replicas")
        Integer readyReplicas,

        @JsonProperty("available_replicas")
        Integer availableReplicas,

        @JsonProperty("updated_replicas")
        Integer updatedReplicas
    ) {}
}
