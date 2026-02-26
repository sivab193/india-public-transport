package com.transport.india.repository;

import com.transport.india.model.Route;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RouteRepository extends JpaRepository<Route, Long> {

    @Query("SELECT r FROM Route r WHERE r.transportId = :transportId ORDER BY r.routeShortName")
    Page<Route> findByTransportId(@Param("transportId") Long transportId, Pageable pageable);
}
