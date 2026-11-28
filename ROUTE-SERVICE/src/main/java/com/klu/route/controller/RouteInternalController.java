package com.klu.route.controller;

import com.klu.route.entity.WasteRoute;
import com.klu.route.repository.WasteRouteRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Internal API consumed by COLLECTION-SERVICE via Eureka load balancing.
 * NOT exposed through the API Gateway.
 */
@RestController
@RequestMapping("/internal/routes")
public class RouteInternalController {

    private final WasteRouteRepository repository;

    public RouteInternalController(WasteRouteRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{id}")
    public ResponseEntity<WasteRoute> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/active")
    public List<WasteRoute> getActiveRoutes() {
        return repository.findByStatusIgnoreCase("ACTIVE");
    }

    /** COLLECTION-SERVICE updates route lifecycle: SCHEDULED when a pickup is booked, COMPLETED when done. */
    @PutMapping("/{id}/status")
    public ResponseEntity<WasteRoute> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null || status.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return repository.findById(id)
                .map(route -> {
                    route.setStatus(status);
                    return ResponseEntity.ok(repository.save(route));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "ROUTE-SERVICE", "status", "UP");
    }
}
