package com.istock.system.repository;

import com.istock.system.entities.PastilleSkuSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PastilleSkuSequenceRepository extends JpaRepository<PastilleSkuSequence, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sequence FROM PastilleSkuSequence sequence WHERE sequence.id = :id")
    Optional<PastilleSkuSequence> findByIdForUpdate(@Param("id") Long id);
}
