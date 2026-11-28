package com.klu.collection.controller;

import com.klu.collection.entity.CollectionRecord;
import com.klu.collection.repository.CollectionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.klu.collection.client.BinClient;
import com.klu.collection.dto.BinDto;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CollectionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CollectionRepository repository;

    @MockitoBean
    private BinClient binClient;

    private BinDto fullBin() {
        BinDto bin = new BinDto();
        bin.setId(1L);
        bin.setBinCode("BIN-IT-1");
        bin.setLocation("Integration St");
        bin.setFillLevel(90);
        bin.setStatus("FULL");
        return bin;
    }

    @BeforeEach
    void resetDb() {
        repository.deleteAll();
    }

    @Test
    void schedulePickup_createsRecord_whenBinIsFull() throws Exception {
        when(binClient.getBinByCode(anyString())).thenReturn(fullBin());

        mockMvc.perform(post("/api/collections")
                        .param("binCode", "BIN-IT-1")
                        .param("collectorName", "ravi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.binCode").value("BIN-IT-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void schedulePickup_rejects_whenBinBelowThreshold() throws Exception {
        BinDto halfBin = fullBin();
        halfBin.setFillLevel(30);
        when(binClient.getBinByCode(anyString())).thenReturn(halfBin);

        mockMvc.perform(post("/api/collections")
                        .param("binCode", "BIN-IT-1")
                        .param("collectorName", "ravi"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void completePickup_marksRecordCompleted() throws Exception {
        when(binClient.getBinByCode(anyString())).thenReturn(fullBin());
        when(binClient.markCollected(anyString())).thenReturn(fullBin());

        mockMvc.perform(post("/api/collections")
                        .param("binCode", "BIN-IT-1")
                        .param("collectorName", "ravi"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/collections/{id}/complete", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void getAllCollections_returnsSeededRecords() throws Exception {
        CollectionRecord record = new CollectionRecord();
        record.setBinCode("BIN-SEED");
        record.setCollectorName("seed");
        record.setCollectionDate("2026-09-20");
        record.setStatus("PENDING");
        repository.save(record);

        mockMvc.perform(get("/api/collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.binCode == 'BIN-SEED')]").exists());
    }
}
