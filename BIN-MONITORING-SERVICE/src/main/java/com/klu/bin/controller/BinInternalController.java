package com.klu.bin.controller;

import com.klu.bin.entity.Bin;
import com.klu.bin.repository.BinRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Internal API consumed by COLLECTION-SERVICE and ROUTE-SERVICE via Eureka load balancing.
 * NOT exposed through the API Gateway, so it is only reachable inside the cluster.
 */
@RestController
@RequestMapping("/internal/bins")
public class BinInternalController {

    private final BinRepository binRepository;

    public BinInternalController(BinRepository binRepository) {
        this.binRepository = binRepository;
    }

    /** Fetch a single bin by its business code (e.g. BIN-001). */
    @GetMapping("/code/{binCode}")
    public ResponseEntity<Bin> getByCode(@PathVariable String binCode) {
        return binRepository.findByBinCode(binCode)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** Fetch a single bin by database id. */
    @GetMapping("/{id}")
    public ResponseEntity<Bin> getById(@PathVariable Long id) {
        return binRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** All bins that have crossed their fill threshold (candidates for pickup). */
    @GetMapping("/full")
    public List<Bin> getFullBins() {
        return binRepository.findByFillLevelGreaterThanEqual(70);
    }

    /** All bins (used by ROUTE-SERVICE for planning). */
    @GetMapping
    public List<Bin> getAllBins() {
        return binRepository.findAll();
    }

    /** Telemetry update from IoT sensors - the high-frequency path. */
    @PutMapping("/{id}/fill-level")
    public ResponseEntity<Bin> updateFillLevel(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer fillLevel = body.get("fillLevel");
        if (fillLevel == null || fillLevel < 0 || fillLevel > 100) {
            return ResponseEntity.badRequest().build();
        }
        return binRepository.findById(id)
                .map(bin -> {
                    bin.setFillLevel(fillLevel);
                    bin.setStatus(fillLevel >= 70 ? "FULL" : fillLevel > 0 ? "PARTIAL" : "EMPTY");
                    Bin saved = binRepository.save(bin);
                    return ResponseEntity.ok(saved);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /** Mark a bin as collected and reset its fill level (called by COLLECTION-SERVICE after a pickup). */
    @PutMapping("/code/{binCode}/collect")
    public ResponseEntity<Bin> markCollected(@PathVariable String binCode) {
        return binRepository.findByBinCode(binCode)
                .map(bin -> {
                    bin.setFillLevel(0);
                    bin.setStatus("EMPTY");
                    return ResponseEntity.ok(binRepository.save(bin));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /** Simple availability probe other services can use at startup or for circuit testing. */
    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("service", "BIN-MONITORING-SERVICE", "status", "UP");
    }
}
