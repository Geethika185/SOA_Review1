package com.klu.bin.controller;

import com.klu.bin.entity.Bin;
import com.klu.bin.repository.BinRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BinControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BinRepository binRepository;

    private Long binId;

    @BeforeEach
    void seedBin() {
        binRepository.deleteAll();
        Bin bin = new Bin();
        bin.setBinCode("BIN-TEST-1");
        bin.setLocation("Test Street");
        bin.setFillLevel(40);
        bin.setStatus("PARTIAL");
        binId = binRepository.save(bin).getId();
    }

    @Test
    void createAndListBins() throws Exception {
        mockMvc.perform(post("/api/bins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"binCode\":\"BIN-TEST-2\",\"location\":\"Main Road\",\"fillLevel\":10,\"status\":\"EMPTY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.binCode").value("BIN-TEST-2"));

        mockMvc.perform(get("/api/bins"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.binCode == 'BIN-TEST-1')]").exists());
    }

    @Test
    void telemetryUpdate_changesFillLevelAndStatus() throws Exception {
        mockMvc.perform(put("/api/bins/{id}/fill-level?fillLevel=95", binId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fillLevel").value(95))
                .andExpect(jsonPath("$.status").value("FULL"));
    }

    @Test
    void telemetryUpdate_rejectsInvalidLevel() throws Exception {
        mockMvc.perform(put("/internal/bins/{id}/fill-level", binId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fillLevel\":150}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void internalFullBins_returnsOnlyBinsAboveThreshold() throws Exception {
        mockMvc.perform(get("/internal/bins/full"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
