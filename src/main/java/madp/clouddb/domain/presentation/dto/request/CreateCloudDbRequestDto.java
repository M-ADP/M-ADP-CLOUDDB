package madp.clouddb.domain.presentation.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Builder;

import java.util.List;

@Builder
public record CreateCloudDbRequestDto(
    @JsonProperty("project_id")
    @NotBlank(message = "project_id는 필수입니다.")
    String projectId,

    @JsonProperty("replicas")
    @Min(value = 1, message = "replicas는 1 이상이어야 합니다.")
    @Max(value = 10, message = "replicas는 10 이하여야 합니다.")
    Integer replicas,

    @JsonProperty("type")
    @NotBlank(message = "type은 필수입니다.")
    String type,

    @JsonProperty("containers")
    @NotEmpty(message = "containers는 최소 1개 이상이어야 합니다.")
    @Valid
    List<ContainerDto> containers
) {
    @Builder
    public record ContainerDto(
        @JsonProperty("name")
        @NotBlank(message = "container name은 필수입니다.")
        String name,

        @JsonProperty("disk")
        @Valid
        DiskDto disk,

        @JsonProperty("resources")
        @Valid
        ResourcesDto resources
    ) {}

    @Builder
    public record DiskDto(
        @JsonProperty("size")
        @NotBlank(message = "disk size는 필수입니다.")
        String size
    ) {}

    @Builder
    public record ResourcesDto(
        @JsonProperty("requests")
        @Valid
        ResourceLimitDto requests,

        @JsonProperty("limits")
        @Valid
        ResourceLimitDto limits
    ) {}

    @Builder
    public record ResourceLimitDto(
        @JsonProperty("cpu")
        @NotBlank(message = "cpu는 필수입니다.")
        String cpu,

        @JsonProperty("memory")
        @NotBlank(message = "memory은 필수입니다.")
        String memory
    ) {}
}
