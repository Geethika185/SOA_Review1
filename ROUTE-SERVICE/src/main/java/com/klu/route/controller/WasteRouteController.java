package com.klu.route.controller;

import com.klu.route.entity.WasteRoute;
import com.klu.route.repository.WasteRouteRepository;
import com.klu.route.service.RouteOptimizationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/routes")
public class WasteRouteController {

    private final WasteRouteRepository repository;
    private final RouteOptimizationService optimizationService;

    public WasteRouteController(WasteRouteRepository repository, RouteOptimizationService optimizationService) {
        this.repository = repository;
        this.optimizationService = optimizationService;
    }

    /** Simple CRUD create (kept for compatibility with the existing frontend). */
    @PostMapping
    public WasteRoute addRoute(@RequestBody WasteRoute route) {
        return repository.save(route);
    }

    /**
     * ROUTE OPTIMIZATION: builds a new route by asking BIN-MONITORING-SERVICE
     * which bins need pickup, ordered most-urgent-first.
     *
     * e.g. POST /api/routes/optimize?routeName=Zone1&startLocation=Depot&endLocation=Depot&assignedVehicle=TN01
     */
    @PostMapping("/optimize")
    public ResponseEntity<?> optimizeRoute(
            @RequestParam(defaultValue = "Optimized Route") String routeName,
            @RequestParam(defaultValue = "Depot") String startLocation,
            @RequestParam(defaultValue = "Depot") String endLocation,
            @RequestParam(required = false) String assignedVehicle) {
        try {
            RouteOptimizationService.OptimizedRoute result =
                    optimizationService.optimizeRoute(routeName, startLocation, endLocation, assignedVehicle);
            return ResponseEntity.ok(Map.of(
                    "route", result.getRoute(),
                    "orderedStops", result.getOrderedStops()));
        } catch (feign.FeignException e) {
            return ResponseEntity.status(503)
                    .body(Map.of("message", "BIN-MONITORING-SERVICE is unreachable: " + e.getMessage()));
        }
    }

    @GetMapping
    public List<WasteRoute> getAllRoutes() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public WasteRoute getRouteById(@PathVariable Long id) {
        return repository.findById(id).orElse(null);
    }

    @PutMapping("/{id}")
    public ResponseEntity<WasteRoute> updateRoute(@PathVariable Long id, @RequestBody WasteRoute updated) {
        return repository.findById(id)
                .map(existing -> {
                    if (updated.getRouteName() != null) existing.setRouteName(updated.getRouteName());
                    if (updated.getStartLocation() != null) existing.setStartLocation(updated.getStartLocation());
                    if (updated.getEndLocation() != null) existing.setEndLocation(updated.getEndLocation());
                    if (updated.getAssignedVehicle() != null) existing.setAssignedVehicle(updated.getAssignedVehicle());
                    if (updated.getStatus() != null) existing.setStatus(updated.getStatus());
                    return ResponseEntity.ok(repository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public String deleteRoute(@PathVariable Long id) {
        repository.deleteById(id);
        return "Route deleted successfully";
    }
}
