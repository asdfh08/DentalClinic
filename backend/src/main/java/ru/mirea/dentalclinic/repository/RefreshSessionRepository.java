package ru.mirea.dentalclinic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.dentalclinic.domain.RefreshSession;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshSessionRepository extends JpaRepository<RefreshSession, UUID> {

    Optional<RefreshSession> findByTokenHash(String tokenHash);

    List<RefreshSession> findByUserIdAndRevokedAtIsNull(UUID userId);

    @Modifying
    @Query("delete from RefreshSession s where s.expiresAt < :threshold")
    int deleteExpiredBefore(@Param("threshold") Instant threshold);
}
