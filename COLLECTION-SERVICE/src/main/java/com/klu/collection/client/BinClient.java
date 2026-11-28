package com.klu.collection.client;

import com.klu.collection.dto.BinDto;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import java.util.List;

/**
 * Inter-service client for BIN-MONITORING-SERVICE.
 * Resolved through Eureka with client-side load balancing.
 */
@FeignClient(name = "BIN-MONITORING-SERVICE", contextId = "binClient")
public interface BinClient {

    @GetMapping("/internal/bins/code/{binCode}")
    BinDto getBinByCode(@PathVariable("binCode") String binCode);

    @GetMapping("/internal/bins/{id}")
    BinDto getBinById(@PathVariable("id") Long id);

    @GetMapping("/internal/bins/full")
    List<BinDto> getFullBins();

    @PutMapping("/internal/bins/code/{binCode}/collect")
    BinDto markCollected(@PathVariable("binCode") String binCode);
}
