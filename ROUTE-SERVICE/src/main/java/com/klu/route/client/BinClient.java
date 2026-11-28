package com.klu.route.client;

import com.klu.route.dto.BinDto;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Inter-service client for BIN-MONITORING-SERVICE.
 * Resolved through Eureka with client-side load balancing.
 */
@FeignClient(name = "BIN-MONITORING-SERVICE", contextId = "routeToBinClient")
public interface BinClient {

    @GetMapping("/internal/bins/full")
    List<BinDto> getFullBins();

    @GetMapping("/internal/bins")
    List<BinDto> getAllBins();
}
