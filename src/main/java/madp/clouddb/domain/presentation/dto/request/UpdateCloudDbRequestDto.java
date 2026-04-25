package madp.clouddb.domain.presentation.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record UpdateCloudDbRequestDto(
    @JsonProperty("container_name")
    @NotBlank(message = "container_name은 필수입니다.")
    String containerName,

    @JsonProperty("replicas")
    @Min(value = 1, message = "replicas는 1 이상이어야 합니다.")
    @Max(value = 10, message = "replicas는 10 이하여야 합니다.")
    Integer replicas,

    @JsonProperty("limits")
    LimitsDto limits,

    @JsonProperty("disk")
    DiskDto disk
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
