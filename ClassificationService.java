package com.ecovision.service;

import com.ecovision.dto.ClassificationResponseDto;
import com.ecovision.dto.ClassificationResponseDto.CategoryScoreDto;
import com.ecovision.dto.ClassificationResponseDto.ModelPredictionDto;
import com.ecovision.dto.StatsResponseDto;
import com.ecovision.dto.StatsResponseDto.CategoryBreakdownItem;
import com.ecovision.entity.ClassificationRecord;
import com.ecovision.entity.EWasteCategory;
import com.ecovision.repository.ClassificationRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
public class ClassificationService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/bmp"
    );

    private final OpenCvVisionService visionService;
    private final RecyclingGuideService recyclingGuideService;
    private final ClassificationRepository repository;
    private final ObjectMapper objectMapper;

    public ClassificationService(OpenCvVisionService visionService,
                                 RecyclingGuideService recyclingGuideService,
                                 ClassificationRepository repository,
                                 ObjectMapper objectMapper) {
        this.visionService = visionService;
        this.recyclingGuideService = recyclingGuideService;
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ClassificationResponseDto classifyAndSave(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an e-waste image file to upload.");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        String originalName = sanitizeFilename(file.getOriginalFilename());
        boolean extAllowed = originalName.toLowerCase(Locale.ROOT).matches(".*\\.(jpg|jpeg|png|webp|bmp)$");

        if (!ALLOWED_CONTENT_TYPES.contains(contentType) && !extAllowed) {
            throw new IllegalArgumentException("Unsupported file format. Upload JPG, PNG, WebP, or BMP images only.");
        }

        byte[] bytes = file.getBytes();
        OpenCvVisionService.VisionResult result = visionService.classifyImage(bytes);

        ClassificationRecord record = new ClassificationRecord();
        record.setOriginalFilename(originalName);
        record.setContentType(contentType.isBlank() ? "image/jpeg" : contentType);
        record.setFileSizeBytes((long) bytes.length);
        record.setImageWidth(result.width());
        record.setImageHeight(result.height());
        record.setPredictedCategory(result.predictedCategory());
        record.setCategoryDisplayName(result.predictedCategory().getDisplayName());
        record.setConfidenceScore(result.confidenceScore());
        record.setConfidenceLevel(result.confidenceLevel());
        record.setInferenceEngine(result.inferenceEngine());
        record.setDemoMode(result.demoMode());
        record.setTopImagenetLabel(result.topImagenetLabel());
        record.setTopImagenetConfidence(result.topImagenetConfidence());
        record.setDecisionBasis(result.decisionBasis());
        record.setAllScoresJson(writeJson(result.categoryScores()));
        record.setTopPredictionsJson(writeJson(result.topPredictions()));
        record.setVisualFeaturesJson(writeJson(result.visualFeatures()));
        record.setThumbnailBase64(result.thumbnailBase64());
        record.setCvPreviewBase64(result.cvPreviewBase64());
        record.setProcessingTimeMs(result.processingTimeMs());

        ClassificationRecord saved = repository.save(record);
        return toDto(saved, true);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getHistory(String categoryParam, String search, int page, int size) {
        EWasteCategory category = EWasteCategory.fromParam(categoryParam);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<ClassificationRecord> resultPage = repository.searchRecords(
                category,
                (search != null && !search.isBlank()) ? search.trim() : null,
                pageable
        );

        List<ClassificationResponseDto> items = resultPage.getContent().stream()
                .map(r -> toDto(r, false))
                .toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("items", items);
        payload.put("page", resultPage.getNumber());
        payload.put("size", resultPage.getSize());
        payload.put("totalElements", resultPage.getTotalElements());
        payload.put("totalPages", resultPage.getTotalPages());
        return payload;
    }

    @Transactional(readOnly = true)
    public ClassificationResponseDto getById(Long id) {
        ClassificationRecord record = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Classification record not found for ID: " + id));
        return toDto(record, true);
    }

    @Transactional
    public void deleteById(Long id) {
        if (!repository.existsById(id)) {
            throw new NoSuchElementException("Classification record not found for ID: " + id);
        }
        repository.deleteById(id);
    }

    @Transactional
    public void deleteAll() {
        repository.deleteAll();
    }

    @Transactional(readOnly = true)
    public StatsResponseDto getStats() {
        long total = repository.count();
        Double avgConf = repository.findAverageConfidence();
        Double avgMs = repository.findAverageProcessingTimeMs();

        Map<EWasteCategory, Long> counts = new EnumMap<>(EWasteCategory.class);
        for (EWasteCategory c : EWasteCategory.values()) counts.put(c, 0L);

        for (Object[] row : repository.countGroupByCategory()) {
            EWasteCategory cat = (EWasteCategory) row[0];
            Long cnt = ((Number) row[1]).longValue();
            counts.put(cat, cnt);
        }

        double co2Total = 0.0;
        String topCatName = "—";
        long topCount = 0;
        Map<String, Long> categoryCountsMap = new LinkedHashMap<>();
        List<CategoryBreakdownItem> breakdown = new ArrayList<>();

        for (EWasteCategory c : EWasteCategory.values()) {
            long cnt = counts.getOrDefault(c, 0L);
            categoryCountsMap.put(c.getDisplayName(), cnt);
            co2Total += cnt * recyclingGuideService.getEstimatedCo2SavedKg(c);
            double pct = total > 0 ? Math.round((cnt * 10000.0) / total) / 100.0 : 0.0;
            breakdown.add(new CategoryBreakdownItem(
                    c.name(), c.getDisplayName(), c.getAccentColor(), c.getIcon(), cnt, pct));
            if (cnt > topCount) {
                topCount = cnt;
                topCatName = c.getDisplayName();
            }
        }

        List<ClassificationResponseDto> recent = repository.findTop5ByOrderByCreatedAtDesc().stream()
                .map(r -> toDto(r, false))
                .toList();

        StatsResponseDto dto = new StatsResponseDto();
        dto.setTotalClassified(total);
        dto.setAverageConfidence(avgConf != null ? Math.round(avgConf * 10.0) / 10.0 : 0.0);
        dto.setAverageProcessingTimeMs(avgMs != null ? Math.round(avgMs * 10.0) / 10.0 : 0.0);
        dto.setSupportedCategories(EWasteCategory.values().length);
        dto.setEstimatedCo2SavedKg(Math.round(co2Total * 10.0) / 10.0);
        dto.setTopCategory(topCatName);
        dto.setInferenceEngine(visionService.getInferenceEngine());
        dto.setModelLoaded(visionService.isModelLoaded());
        dto.setDemoMode(visionService.isDemoMode());
        dto.setOpencvVersion(visionService.getOpencvVersion());
        dto.setCategoryCounts(categoryCountsMap);
        dto.setCategoryBreakdown(breakdown);
        dto.setRecentItems(recent);
        return dto;
    }

    private ClassificationResponseDto toDto(ClassificationRecord r, boolean includeOverlayAndGuide) {
        ClassificationResponseDto dto = new ClassificationResponseDto();
        dto.setId(r.getId());
        dto.setOriginalFilename(r.getOriginalFilename());
        dto.setContentType(r.getContentType());
        dto.setFileSizeBytes(r.getFileSizeBytes());
        dto.setImageWidth(r.getImageWidth());
        dto.setImageHeight(r.getImageHeight());
        dto.setPredictedCategory(r.getPredictedCategory().name());
        dto.setCategoryDisplayName(r.getPredictedCategory().getDisplayName());
        dto.setCategorySlug(r.getPredictedCategory().getSlug());
        dto.setCategoryIcon(r.getPredictedCategory().getIcon());
        dto.setAccentColor(r.getPredictedCategory().getAccentColor());
        dto.setConfidenceScore(r.getConfidenceScore());
        dto.setConfidenceLevel(r.getConfidenceLevel());
        dto.setInferenceEngine(r.getInferenceEngine());
        dto.setDemoMode(r.getDemoMode());
        dto.setTopImagenetLabel(r.getTopImagenetLabel());
        dto.setTopImagenetConfidence(r.getTopImagenetConfidence());
        dto.setDecisionBasis(r.getDecisionBasis());
        dto.setThumbnailBase64(r.getThumbnailBase64());
        dto.setProcessingTimeMs(r.getProcessingTimeMs());
        dto.setCreatedAt(r.getCreatedAt());

        dto.setCategoryScores(readScores(r.getAllScoresJson()));
        dto.setTopModelPredictions(readPredictions(r.getTopPredictionsJson()));
        dto.setVisualFeatures(readFeatures(r.getVisualFeaturesJson()));

        if (includeOverlayAndGuide) {
            dto.setCvPreviewBase64(r.getCvPreviewBase64());
            dto.setRecyclingGuide(recyclingGuideService.getGuide(r.getPredictedCategory()));
        }
        return dto;
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) return "uploaded-image.jpg";
        String base = name.replace("\\", "/");
        int idx = base.lastIndexOf('/');
        if (idx >= 0) base = base.substring(idx + 1);
        base = base.replaceAll("[^a-zA-Z0-9._-]", "_");
        return base.length() > 180 ? base.substring(base.length() - 180) : base;
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<CategoryScoreDto> readScores(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<ModelPredictionDto> readPredictions(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, Object> readFeatures(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }
}
