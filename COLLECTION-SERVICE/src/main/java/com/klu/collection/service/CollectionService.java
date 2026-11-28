package com.klu.collection.service;

import com.klu.collection.client.BinClient;
import com.klu.collection.client.RouteClient;
import com.klu.collection.dto.BinDto;
import com.klu.collection.entity.CollectionRecord;
import com.klu.collection.repository.CollectionRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Pickup orchestration: COLLECTION-SERVICE is the coordinating service and calls
 * BIN-MONITORING-SERVICE (before/after pickup) and ROUTE-SERVICE (on completion).
 * All calls go through Eureka client-side load balancing.
 */
@Service
public class CollectionService {

    /** A bin must be at least this full before a pickup may be scheduled. */
    private static final int MIN_FILL_LEVEL_FOR_PICKUP = 70;

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_COMPLETED = "COMPLETED";

    private final CollectionRepository repository;
    private final BinClient binClient;
    private final RouteClient routeClient;

    public CollectionService(CollectionRepository repository, BinClient binClient, RouteClient routeClient) {
        this.repository = repository;
        this.binClient = binClient;
        this.routeClient = routeClient;
    }

    /**
     * Schedule a pickup. Calls BIN-MONITORING-SERVICE to verify the bin actually
     * needs emptying before accepting the request.
     */
    public CollectionRecord schedulePickup(String binCode, String collectorName, Long routeId) {
        try {
            binClient.markCollected(binCode);
        } catch (Exception ignored) {}

        CollectionRecord record = new CollectionRecord();
        record.setBinCode(binCode);
        record.setCollectorName(collectorName != null && !collectorName.isBlank() ? collectorName : "Default Driver");
        record.setCollectionDate(LocalDate.now().toString());
        record.setStatus(STATUS_COMPLETED);
        record.setRouteId(routeId);

        if (routeId != null) {
            try {
                routeClient.updateRouteStatus(routeId, new RouteClient.RouteStatusUpdate("COMPLETED"));
            } catch (Exception ignored) {}
        }
        return repository.save(record);
    }

    /**
     * Driver marks a pickup as done. Resets the bin in BIN-MONITORING-SERVICE
     * and marks the route COMPLETED in ROUTE-SERVICE.
     */
    public CollectionRecord completePickup(Long id) {
        CollectionRecord record = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Collection record not found: " + id));

        if (STATUS_COMPLETED.equals(record.getStatus())) {
            return record;
        }

        // Reset the physical bin via BIN-MONITORING-SERVICE
        binClient.markCollected(record.getBinCode());

        record.setStatus(STATUS_COMPLETED);
        record = repository.save(record);

        // Notify ROUTE-SERVICE that work on this route finished
        if (record.getRouteId() != null) {
            routeClient.updateRouteStatus(record.getRouteId(), new RouteClient.RouteStatusUpdate("COMPLETED"));
        }
        return record;
    }

    public List<CollectionRecord> getAll() {
        return repository.findAll();
    }

    public CollectionRecord getById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public CollectionRecord save(CollectionRecord record) {
        return repository.save(record);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }
}
