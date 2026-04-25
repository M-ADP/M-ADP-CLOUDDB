package madp.clouddb.domain.presentation.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record SqlExecuteRequestDto(
    @JsonProperty("sql")
    @NotBlank(message = "sql은 필수입니다.")
    String sql
) {}
