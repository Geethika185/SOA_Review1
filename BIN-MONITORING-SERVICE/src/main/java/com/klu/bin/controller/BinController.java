package com.klu.bin.controller;

import com.klu.bin.entity.Bin;
import com.klu.bin.repository.BinRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bins")
public class BinController {

    private final BinRepository binRepository;

    @org.springframework.beans.factory.annotation.Value("${server.port:8082}")
    private String serverPort;

    public BinController(BinRepository binRepository) {
        this.binRepository = binRepository;
    }

    // Add a new bin
    @PostMapping
    public Bin addBin(@RequestBody Bin bin) {
        return binRepository.save(bin);
    }

    // Get all bins (with load-balancing instance port header)
    @GetMapping
    public ResponseEntity<List<Bin>> getAllBins(jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("X-Instance-Port", serverPort);
        response.setHeader("X-Service-Instance", "BIN-MONITORING-SERVICE:" + serverPort);
        return ResponseEntity.ok(binRepository.findAll());
    }

    // Update entire bin (Full CRUD support)
    @PutMapping("/{id}")
    public ResponseEntity<Bin> updateBin(@PathVariable Long id, @RequestBody Bin updated) {
        return binRepository.findById(id)
                .map(existing -> {
                    if (updated.getBinCode() != null) existing.setBinCode(updated.getBinCode());
                    if (updated.getLocation() != null) existing.setLocation(updated.getLocation());
                    if (updated.getFillLevel() >= 0) {
                        existing.setFillLevel(updated.getFillLevel());
                        existing.setStatus(updated.getFillLevel() >= 70 ? "FULL" : updated.getFillLevel() > 0 ? "PARTIAL" : "EMPTY");
                    }
                    if (updated.getStatus() != null && !updated.getStatus().isBlank()) {
                        existing.setStatus(updated.getStatus());
                    }
                    return ResponseEntity.ok(binRepository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Get bin by ID
    @GetMapping("/{id}")
    public Bin getBinById(@PathVariable Long id) {
        return binRepository.findById(id).orElse(null);
    }

    // IoT sensor telemetry - update bin fill level dynamically
    @PutMapping("/{id}/fill-level")
    public ResponseEntity<Bin> updateFillLevel(@PathVariable Long id, @RequestParam int fillLevel) {
        return binRepository.findById(id)
                .map(bin -> {
                    bin.setFillLevel(fillLevel);
                    bin.setStatus(fillLevel >= 70 ? "FULL" : fillLevel > 0 ? "PARTIAL" : "EMPTY");
                    return ResponseEntity.ok(binRepository.save(bin));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Delete bin
    @DeleteMapping("/{id}")
    public String deleteBin(@PathVariable Long id) {
        binRepository.deleteById(id);
        return "Bin deleted successfully";
    }
}