package com.ecovision.controller;

import com.ecovision.dto.ClassificationResponseDto;
import com.ecovision.dto.RecyclingGuideDto;
import com.ecovision.dto.StatsResponseDto;
import com.ecovision.repository.ClassificationRepository;
import com.ecovision.service.ClassificationService;
import com.ecovision.service.OpenCvVisionService;
import com.ecovision.service.RecyclingGuideService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ClassificationController {

    private final ClassificationService classificationService;
    private final RecyclingGuideService recyclingGuideService;
    private final OpenCvVisionService visionService;
    private final ClassificationRepository repository;

    public ClassificationController(ClassificationService classificationService,
                                    RecyclingGuideService recyclingGuideService,
                                    OpenCvVisionService visionService,
                                    ClassificationRepository repository) {
        this.classificationService = classificationService;
        this.recyclingGuideService = recyclingGuideService;
        this.visionService = visionService;
        this.repository = repository;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("application", "EcoVision AI Backend");
        body.put("timestamp", Instant.now().toString());
        body.put("opencvReady", visionService.isOpencvReady());
        body.put("opencvVersion", visionService.getOpencvVersion());
        body.put("modelLoaded", visionService.isModelLoaded());
        body.put("demoMode", visionService.isDemoMode());
        body.put("inferenceEngine", visionService.getInferenceEngine());
        try {
            long total = repository.count();
            body.put("databaseStatus", "CONNECTED");
            body.put("totalRecords", total);
        } catch (Exception e) {
            body.put("databaseStatus", "ERROR: " + e.getMessage());
        }
        return ResponseEntity.ok(body);
    }

    @PostMapping(value = "/classify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ClassificationResponseDto> classify(@RequestParam("file") MultipartFile file)
            throws IOException {
        ClassificationResponseDto result = classificationService.classifyAndSave(file);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> history(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "12") int size) {
        return ResponseEntity.ok(classificationService.getHistory(category, search, page, size));
    }

    @GetMapping("/history/{id}")
    public ResponseEntity<ClassificationResponseDto> getHistoryItem(@PathVariable Long id) {
        return ResponseEntity.ok(classificationService.getById(id));
    }

    @DeleteMapping("/history/{id}")
    public ResponseEntity<Map<String, Object>> deleteHistoryItem(@PathVariable Long id) {
        classificationService.deleteById(id);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }

    @DeleteMapping("/history")
    public ResponseEntity<Map<String, Object>> clearHistory() {
        classificationService.deleteAll();
        return ResponseEntity.ok(Map.of("cleared", true));
    }

    @GetMapping("/stats")
    public ResponseEntity<StatsResponseDto> stats() {
        return ResponseEntity.ok(classificationService.getStats());
    }

    @GetMapping("/categories")
    public ResponseEntity<List<RecyclingGuideDto>> categories() {
        return ResponseEntity.ok(recyclingGuideService.getAllGuides());
    }
}
