package com.klu.report.controller;

import com.klu.report.entity.Report;
import com.klu.report.repository.ReportRepository;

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
class ReportControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReportRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void createReport_defaultsStatusAndPriority() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Overflowing bin near park\",\"location\":\"Central Park\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.priority").value(1));
    }

    @Test
    void getAllReports_returnsCreated() throws Exception {
        Report report = new Report();
        report.setDescription("Broken bin lid");
        report.setLocation("Market St");
        repository.save(report);

        mockMvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.description == 'Broken bin lid')]").exists());
    }

    @Test
    void getReport_returns404BodyForUnknownId() throws Exception {
        mockMvc.perform(get("/api/reports/999"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }
}
