package com.transport.india.repository;

import com.transport.india.model.Transport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TransportRepository extends JpaRepository<Transport, Long> {

    Optional<Transport> findByCityNameIgnoreCase(String cityName);
}
