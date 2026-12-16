package com.truthlens.api.repository;

import com.truthlens.api.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update RefreshTokenEntity t set t.revokedAt = :at where t.familyId = :familyId and t.revokedAt is null")
    int revokeFamily(@Param("familyId") String familyId, @Param("at") Instant at);

    @Modifying
    @Query("update RefreshTokenEntity t set t.revokedAt = :at where t.tokenHash = :tokenHash and t.revokedAt is null")
    int revokeToken(@Param("tokenHash") String tokenHash, @Param("at") Instant at);

    List<RefreshTokenEntity> findByUser_IdAndRevokedAtIsNull(Long userId);
}
