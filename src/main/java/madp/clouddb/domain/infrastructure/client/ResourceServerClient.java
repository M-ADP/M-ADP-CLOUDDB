package madp.clouddb.domain.infrastructure.client;

import madp.clouddb.domain.infrastructure.client.fallback.ResourceServerClientFallback;
import madp.clouddb.domain.infrastructure.client.request.InfraCreateCloudDbRequestDto;
import madp.clouddb.domain.infrastructure.client.request.InfraSqlExecuteRequestDto;
import madp.clouddb.domain.infrastructure.client.request.InfraUpdateCloudDbRequestDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbCreateResponseDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbDeleteResponseDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbUpdateResponseDto;
import madp.clouddb.domain.infrastructure.client.response.SqlExecuteResponseDto;
import madp.clouddb.global.configuration.InternalServiceCommunicationConfiguration;
import madp.clouddb.global.presentation.dto.response.ApiResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(
    name = "resource-server",
    url = "${resource-server.url}",
    fallback = ResourceServerClientFallback.class,
    configuration = InternalServiceCommunicationConfiguration.class
)
public interface ResourceServerClient {

    @PostMapping("/internal/databases")
    ApiResponseDto<CloudDbCreateResponseDto> createDatabase(
        @RequestBody InfraCreateCloudDbRequestDto request
    );

    @GetMapping("/internal/databases")
    ApiResponseDto<Object> getDatabases(
        @RequestParam("project_id") String projectId
    );

    @GetMapping("/internal/databases/{name}")
    ApiResponseDto<Object> getDatabase(
        @PathVariable("name") String name,
        @RequestParam("project_id") String projectId
    );

    @PatchMapping("/internal/databases/{name}")
    ApiResponseDto<CloudDbUpdateResponseDto> updateDatabase(
        @PathVariable("name") String name,
        @RequestParam("project_id") String projectId,
        @RequestBody InfraUpdateCloudDbRequestDto request
    );

    @DeleteMapping("/internal/databases/{name}")
    ApiResponseDto<CloudDbDeleteResponseDto> deleteDatabase(
        @PathVariable("name") String name,
        @RequestParam("project_id") String projectId
    );

    @PostMapping("/internal/databases/{name}/sql")
    ApiResponseDto<SqlExecuteResponseDto> executeSql(
        @PathVariable("name") String name,
        @RequestParam("project_id") String projectId,
        @RequestBody InfraSqlExecuteRequestDto request
    );
}
