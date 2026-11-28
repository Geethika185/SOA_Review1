package com.klu.report.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.klu.report.entity.Report;
import com.klu.report.repository.ReportRepository;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportRepository repository;

    public ReportController(ReportRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public Report createReport(@RequestBody Report report) {
        if (report.getStatus() == null) {
            report.setStatus("PENDING");
        }
        if (report.getPriority() == 0) {
            report.setPriority(1);
        }
        return repository.save(report);
    }

    @GetMapping
    public List<Report> getAllReports() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public Report getReport(@PathVariable Long id) {
        return repository.findById(id).orElse(null);
    }

    @PutMapping("/{id}")
    public org.springframework.http.ResponseEntity<Report> updateReport(@PathVariable Long id, @RequestBody Report updated) {
        return repository.findById(id)
                .map(existing -> {
                    if (updated.getCitizenName() != null) existing.setCitizenName(updated.getCitizenName());
                    if (updated.getLocation() != null) existing.setLocation(updated.getLocation());
                    if (updated.getDescription() != null) existing.setDescription(updated.getDescription());
                    if (updated.getStatus() != null) existing.setStatus(updated.getStatus());
                    if (updated.getAssignedWorker() != null) existing.setAssignedWorker(updated.getAssignedWorker());
                    if (updated.getPriority() > 0) existing.setPriority(updated.getPriority());
                    if (updated.getLatitude() != 0) existing.setLatitude(updated.getLatitude());
                    if (updated.getLongitude() != 0) existing.setLongitude(updated.getLongitude());
                    if (updated.getImageUrl() != null) existing.setImageUrl(updated.getImageUrl());
                    return org.springframework.http.ResponseEntity.ok(repository.save(existing));
                })
                .orElse(org.springframework.http.ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/status")
    public org.springframework.http.ResponseEntity<Report> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return repository.findById(id)
                .map(report -> {
                    report.setStatus(status);
                    return org.springframework.http.ResponseEntity.ok(repository.save(report));
                })
                .orElse(org.springframework.http.ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public String deleteReport(@PathVariable Long id) {
        repository.deleteById(id);
        return "Report deleted successfully";
    }
}