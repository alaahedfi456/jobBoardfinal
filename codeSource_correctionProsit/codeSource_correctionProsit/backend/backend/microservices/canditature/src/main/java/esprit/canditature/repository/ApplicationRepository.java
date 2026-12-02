package esprit.canditature.repository;

import esprit.canditature.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    @Query("""
            SELECT a FROM Application a
            WHERE (:candidateId IS NULL OR a.candidateId = :candidateId)
              AND (:jobId IS NULL OR a.jobId = :jobId)
            ORDER BY a.applicationDate DESC, a.id DESC
            """)
    List<Application> search(@Param("candidateId") Long candidateId, @Param("jobId") Long jobId);
}
