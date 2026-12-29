package com.ecovision;

import com.ecovision.dto.ClassificationResponseDto.ModelPredictionDto;
import com.ecovision.entity.EWasteCategory;
import com.ecovision.service.OpenCvVisionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EcoVisionIntegrationTest {

    @Autowired
    private OpenCvVisionService visionService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void openCvAndOnnxModelLoadAndClassifySamples() throws Exception {
        assertTrue(visionService.isOpencvReady(), "OpenCV native library should be loaded");
        assertTrue(visionService.isModelLoaded(), "MobileNetV2 ONNX model should load via OpenCV DNN");
        assertFalse(visionService.isDemoMode(), "Should NOT be in demo mode when ONNX model is present");

        Path samplesDir = Path.of("..", "frontend", "images", "samples");
        Map<String, EWasteCategory> expected = new LinkedHashMap<>();
        expected.put("mobile-phone.jpg", EWasteCategory.MOBILE_PHONES);
        expected.put("batteries.jpg", EWasteCategory.BATTERIES);
        expected.put("laptop.jpg", EWasteCategory.COMPUTERS_LAPTOPS);
        expected.put("circuit-board.jpg", EWasteCategory.CIRCUIT_BOARDS);
        expected.put("accessories.jpg", EWasteCategory.ELECTRONIC_ACCESSORIES);

        java.util.List<String> mismatches = new java.util.ArrayList<>();
        System.out.println("\n===== REAL OPENCV DNN + MOBILENETV2 TEST RESULTS =====");
        for (var entry : expected.entrySet()) {
            Path p = samplesDir.resolve(entry.getKey());
            assertTrue(Files.exists(p), "Missing sample image: " + p);
            byte[] bytes = Files.readAllBytes(p);
            OpenCvVisionService.VisionResult res = visionService.classifyImage(bytes);

            System.out.println("\nImage: " + entry.getKey() + " -> Predicted: " + res.predictedCategory()
                    + " (" + res.confidenceScore() + "%, " + res.confidenceLevel() + ") in " + res.processingTimeMs() + "ms");
            System.out.println("  Top-5 MobileNetV2 raw predictions:");
            for (ModelPredictionDto mp : res.topPredictions()) {
                System.out.println("    - " + mp.getLabel() + ": " + mp.getProbability() + "% (mapped=" + mp.getMappedCategory() + ")");
            }
            System.out.println("  OpenCV features: green=" + res.visualFeatures().get("pcbGreenPct")
                    + "%, copper=" + res.visualFeatures().get("copperGoldPct")
                    + "%, dark=" + res.visualFeatures().get("darkSurfacePct")
                    + "%, metal=" + res.visualFeatures().get("metallicNeutralPct")
                    + "%, edge=" + res.visualFeatures().get("edgeDensityPct")
                    + "%, vertRatio=" + res.visualFeatures().get("verticalEdgeRatio")
                    + ", rects=" + res.visualFeatures().get("smallRectComponents")
                    + ", vBars=" + res.visualFeatures().get("verticalBarContours")
                    + ", sat=" + res.visualFeatures().get("meanSaturation"));
            System.out.println("  Category scores: " + res.categoryScores().stream()
                    .map(s -> s.getDisplayName() + "=" + s.getScore() + "%").toList());
            System.out.println("  Basis: " + res.decisionBasis());

            assertNotNull(res.thumbnailBase64());
            assertTrue(res.thumbnailBase64().startsWith("data:image/jpeg;base64,"));
            assertNotNull(res.cvPreviewBase64());
            if (entry.getValue() != res.predictedCategory()) {
                mismatches.add(entry.getKey() + ": expected=" + entry.getValue() + ", got=" + res.predictedCategory());
            }
        }
        System.out.println("======================================================\n");
        assertTrue(mismatches.isEmpty(), "Mismatches: " + mismatches);
    }

    @Test
    void restApiEndToEndLifecycleWorks() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.opencvReady").value(true))
                .andExpect(jsonPath("$.modelLoaded").value(true))
                .andExpect(jsonPath("$.demoMode").value(false));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        byte[] phoneBytes = Files.readAllBytes(Path.of("..", "frontend", "images", "samples", "mobile-phone.jpg"));
        MockMultipartFile file = new MockMultipartFile("file", "my-phone.jpg", "image/jpeg", phoneBytes);

        mockMvc.perform(multipart("/api/classify").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.predictedCategory").value("MOBILE_PHONES"))
                .andExpect(jsonPath("$.recyclingGuide.hazardLevel").value("High"))
                .andExpect(jsonPath("$.topModelPredictions.length()").value(5));

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClassified").value(1));
    }
}
