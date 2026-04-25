package madp.clouddb.domain.infrastructure.client.fallback;

import lombok.extern.slf4j.Slf4j;
import madp.clouddb.domain.infrastructure.client.ResourceServerClient;
import madp.clouddb.domain.infrastructure.client.request.InfraCreateCloudDbRequestDto;
import madp.clouddb.domain.infrastructure.client.request.InfraSqlExecuteRequestDto;
import madp.clouddb.domain.infrastructure.client.request.InfraUpdateCloudDbRequestDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbCreateResponseDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbDeleteResponseDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbUpdateResponseDto;
import madp.clouddb.domain.infrastructure.client.response.SqlExecuteResponseDto;
import madp.clouddb.global.exception.service.ExternalServiceUnavailableException;
import madp.clouddb.global.presentation.dto.response.ApiResponseDto;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ResourceServerClientFallback implements ResourceServerClient {

    @Override
    public ApiResponseDto<CloudDbCreateResponseDto> createDatabase(InfraCreateCloudDbRequestDto request) {
        log.error("[ResourceServerClientFallback] createDatabase failed - service unavailable");
        throw new ExternalServiceUnavailableException("ResourceServer");
    }

    @Override
    public ApiResponseDto<Object> getDatabases(String projectId) {
        log.error("[ResourceServerClientFallback] getDatabases failed - service unavailable");
        throw new ExternalServiceUnavailableException("ResourceServer");
    }

    @Override
    public ApiResponseDto<Object> getDatabase(String name, String projectId) {
        log.error("[ResourceServerClientFallback] getDatabase failed - service unavailable");
        throw new ExternalServiceUnavailableException("ResourceServer");
    }

    @Override
    public ApiResponseDto<CloudDbUpdateResponseDto> updateDatabase(String name, String projectId, InfraUpdateCloudDbRequestDto request) {
        log.error("[ResourceServerClientFallback] updateDatabase failed - service unavailable");
        throw new ExternalServiceUnavailableException("ResourceServer");
    }

    @Override
    public ApiResponseDto<CloudDbDeleteResponseDto> deleteDatabase(String name, String projectId) {
        log.error("[ResourceServerClientFallback] deleteDatabase failed - service unavailable");
        throw new ExternalServiceUnavailableException("ResourceServer");
    }

    @Override
    public ApiResponseDto<SqlExecuteResponseDto> executeSql(String name, String projectId, InfraSqlExecuteRequestDto request) {
        log.error("[ResourceServerClientFallback] executeSql failed - service unavailable");
        throw new ExternalServiceUnavailableException("ResourceServer");
    }
}
