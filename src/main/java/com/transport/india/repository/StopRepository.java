package com.transport.india.repository;

import com.transport.india.model.Stop;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface StopRepository extends JpaRepository<Stop, Long> {

    @Query("SELECT s FROM Stop s WHERE s.transportId = :transportId ORDER BY s.stopName")
    Page<Stop> findByTransportId(@Param("transportId") Long transportId, Pageable pageable);
}
