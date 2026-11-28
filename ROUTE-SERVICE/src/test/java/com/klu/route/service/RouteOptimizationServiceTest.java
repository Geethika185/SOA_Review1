package com.klu.route.service;

import com.klu.route.client.BinClient;
import com.klu.route.dto.BinDto;
import com.klu.route.entity.WasteRoute;
import com.klu.route.repository.WasteRouteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouteOptimizationServiceTest {

    @Mock
    private BinClient binClient;

    @Mock
    private WasteRouteRepository routeRepository;

    private RouteOptimizationService service;

    @BeforeEach
    void setUp() {
        service = new RouteOptimizationService(binClient, routeRepository);
    }

    private BinDto bin(String code, String location, int fillLevel) {
        BinDto bin = new BinDto();
        bin.setBinCode(code);
        bin.setLocation(location);
        bin.setFillLevel(fillLevel);
        return bin;
    }

    @Test
    void optimizeRoute_ordersStopsByUrgency() {
        when(binClient.getFullBins()).thenReturn(List.of(
                bin("BIN-A", "Park", 75),
                bin("BIN-B", "Mall", 95),
                bin("BIN-C", "School", 85)));
        when(routeRepository.save(any())).thenAnswer(inv -> {
            WasteRoute r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });

        RouteOptimizationService.OptimizedRoute result =
                service.optimizeRoute("Zone-1", "Depot", "Depot", "TN01");

        List<String> stops = result.getOrderedStops();
        assertEquals(3, stops.size());
        assertTrue(stops.get(0).startsWith("BIN-B")); // 95%
        assertTrue(stops.get(1).startsWith("BIN-C")); // 85%
        assertTrue(stops.get(2).startsWith("BIN-A")); // 75%
        assertEquals("ACTIVE", result.getRoute().getStatus());
    }

    @Test
    void optimizeRoute_withNoFullBins_marksNoPickupsRequired() {
        when(binClient.getFullBins()).thenReturn(List.of());
        when(routeRepository.save(any())).thenAnswer(inv -> {
            WasteRoute r = inv.getArgument(0);
            r.setId(2L);
            return r;
        });

        RouteOptimizationService.OptimizedRoute result =
                service.optimizeRoute("Zone-2", "Depot", "Depot", null);

        assertTrue(result.getOrderedStops().isEmpty());
        assertEquals("NO_PICKUPS_REQUIRED", result.getRoute().getStatus());
    }
}
