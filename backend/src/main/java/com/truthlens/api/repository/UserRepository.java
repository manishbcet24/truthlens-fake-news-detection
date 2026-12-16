package com.truthlens.api.repository;

import com.truthlens.api.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);

    @Query("select u from UserEntity u where (:query is null or lower(u.fullName) like concat('%', lower(:query), '%') or lower(u.email) like concat('%', lower(:query), '%'))")
    Page<UserEntity> searchUsers(@Param("query") String query, Pageable pageable);
}
