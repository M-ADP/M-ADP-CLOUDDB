package madp.clouddb.domain.domain.repository;

import madp.clouddb.domain.domain.entity.CloudDbEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CloudDbRepository extends JpaRepository<CloudDbEntity, Long> {

    @Query("select c from CloudDbEntity c where c.projectId = :projectId")
    List<CloudDbEntity> findAllByProjectId(String projectId);

    @Query("select c from CloudDbEntity c where c.cloudDbId = :cloudDbId and c.projectId = :projectId")
    Optional<CloudDbEntity> findByCloudDbIdAndProjectId(String cloudDbId, String projectId);

    @Query("select c.cloudDbId from CloudDbEntity c where c.projectId = :projectId")
    List<String> findAllCloudDbIdsByProjectId(String projectId);

    @Modifying
    @Query("delete from CloudDbEntity c where c.cloudDbId = :cloudDbId and c.projectId = :projectId")
    void deleteByCloudDbIdAndProjectId(String cloudDbId, String projectId);

    boolean existsByCloudDbId(String cloudDbId);
}
