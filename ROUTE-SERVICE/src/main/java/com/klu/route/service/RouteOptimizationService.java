package com.klu.route.service;

import com.klu.route.client.BinClient;
import com.klu.route.dto.BinDto;
import com.klu.route.entity.WasteRoute;
import com.klu.route.repository.WasteRouteRepository;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Route optimization: asks BIN-MONITORING-SERVICE which bins are full,
 * then builds a priority-ordered collection route (most critical bins first).
 */
@Service
public class RouteOptimizationService {

    private final BinClient binClient;
    private final WasteRouteRepository routeRepository;

    public RouteOptimizationService(BinClient binClient, WasteRouteRepository routeRepository) {
        this.binClient = binClient;
        this.routeRepository = routeRepository;
    }

    /**
     * Builds an optimized route: pulls bins over the threshold from
     * BIN-MONITORING-SERVICE and orders them by urgency (fill level desc).
     * Persists the plan as a WasteRoute and returns it with the ordered stop list.
     */
    public OptimizedRoute optimizeRoute(String routeName, String startLocation, String endLocation, String assignedVehicle) {
        List<BinDto> fullBins = new ArrayList<>(binClient.getFullBins());

        // most urgent bins first
        fullBins.sort(Comparator.comparingInt(BinDto::getFillLevel).reversed());

        List<String> orderedStops = new ArrayList<>();
        for (BinDto bin : fullBins) {
            orderedStops.add(bin.getBinCode() + " (" + bin.getLocation() + " - " + bin.getFillLevel() + "%)");
        }

        WasteRoute route = new WasteRoute();
        route.setRouteName(routeName);
        route.setStartLocation(startLocation);
        route.setEndLocation(endLocation);
        route.setAssignedVehicle(assignedVehicle);
        route.setStatus(fullBins.isEmpty() ? "NO_PICKUPS_REQUIRED" : "ACTIVE");
        route = routeRepository.save(route);

        return new OptimizedRoute(route, orderedStops);
    }

    /** Result DTO: the saved route plus its priority-ordered stop list. */
    public static class OptimizedRoute {
        private final WasteRoute route;
        private final List<String> orderedStops;

        public OptimizedRoute(WasteRoute route, List<String> orderedStops) {
            this.route = route;
            this.orderedStops = orderedStops;
        }

        public WasteRoute getRoute() {
            return route;
        }

        public List<String> getOrderedStops() {
            return orderedStops;
        }
    }
}
