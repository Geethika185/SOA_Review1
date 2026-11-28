package com.klu.route.repository;

import com.klu.route.entity.WasteRoute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WasteRouteRepository
        extends JpaRepository<WasteRoute, Long> {

    List<WasteRoute> findByStatusIgnoreCase(String status);
}