package org.revisia.quiz;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.*;

public interface QuizRepository extends JpaRepository<Quiz, String> {
    List<Quiz> findByTeacherIdOrderByCreatedAtDesc(String teacherId);
    List<Quiz> findByStatusOrderByPublishedAtDesc(QuizStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quiz q where q.id = :id")
    Optional<Quiz> findLockedById(@Param("id") String id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quiz q where q.status = :status order by q.createdAt asc")
    List<Quiz> findNextJobs(@Param("status") QuizStatus status, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quiz q where q.status = :status and q.leaseUntil < :now order by q.leaseUntil asc")
    List<Quiz> findExpiredJobs(@Param("status") QuizStatus status, @Param("now") Instant now, Pageable pageable);
}
