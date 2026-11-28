package com.klu.collection.controller;

import com.klu.collection.entity.CollectionRecord;
import com.klu.collection.service.CollectionService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/collections")
public class CollectionController {

    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @PostMapping
    public ResponseEntity<?> addCollection(@RequestBody(required = false) Map<String, Object> body) {
        if (body == null) {
            body = Map.of();
        }
        String binCode = body.get("binCode") != null ? String.valueOf(body.get("binCode")) : null;
        String collectorName = body.get("collectorName") != null ? String.valueOf(body.get("collectorName")) : "Default Driver";
        Long routeId = null;
        if (body.get("routeId") != null) {
            try {
                routeId = Long.parseLong(String.valueOf(body.get("routeId")));
            } catch (NumberFormatException ignored) {}
        }

        if (binCode == null || binCode.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "binCode parameter is required"));
        }

        try {
            return ResponseEntity.ok(collectionService.schedulePickup(binCode, collectorName, routeId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("message", "Error scheduling pickup: " + e.getMessage()));
        }
    }

    @GetMapping
    public List<CollectionRecord> getAllCollections() {
        return collectionService.getAll();
    }

    @GetMapping("/{id}")
    public CollectionRecord getById(@PathVariable Long id) {
        return collectionService.getById(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateCollection(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        CollectionRecord record = collectionService.getById(id);
        if (record == null) {
            return ResponseEntity.notFound().build();
        }
        if (body != null) {
            if (body.get("binCode") != null) record.setBinCode(String.valueOf(body.get("binCode")));
            if (body.get("collectorName") != null) record.setCollectorName(String.valueOf(body.get("collectorName")));
            if (body.get("collectionDate") != null) record.setCollectionDate(String.valueOf(body.get("collectionDate")));
            if (body.get("status") != null) record.setStatus(String.valueOf(body.get("status")));
            if (body.get("routeId") != null) {
                try {
                    record.setRouteId(Long.parseLong(String.valueOf(body.get("routeId"))));
                } catch (NumberFormatException ignored) {}
            }
        }
        return ResponseEntity.ok(collectionService.save(record));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<?> completePickup(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(collectionService.completePickup(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public String deleteCollection(@PathVariable Long id) {
        collectionService.delete(id);
        return "Collection deleted successfully";
    }
}
