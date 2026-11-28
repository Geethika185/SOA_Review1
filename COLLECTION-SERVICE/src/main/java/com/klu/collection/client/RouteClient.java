package com.klu.collection.client;

import com.klu.collection.dto.RouteDto;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * Inter-service client for ROUTE-SERVICE.
 * Resolved through Eureka with client-side load balancing.
 */
@FeignClient(name = "ROUTE-SERVICE", contextId = "routeClient")
public interface RouteClient {

    @GetMapping("/internal/routes/{id}")
    RouteDto getRoute(@PathVariable("id") Long id);

    @GetMapping("/internal/routes/active")
    List<RouteDto> getActiveRoutes();

    @PutMapping("/internal/routes/{id}/status")
    RouteDto updateRouteStatus(@PathVariable("id") Long id, @RequestBody RouteStatusUpdate update);

    /** Request body for status updates. */
    class RouteStatusUpdate {
        private String status;

        public RouteStatusUpdate() {
        }

        public RouteStatusUpdate(String status) {
            this.status = status;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
}
