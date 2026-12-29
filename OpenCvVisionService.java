package com.ecovision.service;

import com.ecovision.dto.ClassificationResponseDto.CategoryScoreDto;
import com.ecovision.dto.ClassificationResponseDto.ModelPredictionDto;
import com.ecovision.entity.EWasteCategory;
import jakarta.annotation.PostConstruct;
import nu.pattern.OpenCV;
import org.opencv.core.*;
import org.opencv.dnn.Dnn;
import org.opencv.dnn.Net;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Pure-Java Computer Vision & Deep Learning classification engine powered by OpenCV for Java.
 *
 * <p>Pipeline:
 * <ol>
 *   <li>Image decoding, validation, resizing &amp; thumbnail generation via OpenCV Imgcodecs/Imgproc.</li>
 *   <li>Visual feature extraction via HSV color masks, Canny edge detection, Sobel gradient
 *       orientation, contour geometry, and Laplacian sharpness.</li>
 *   <li>Neural network inference using pretrained MobileNetV2 (ONNX) loaded via OpenCV DNN
 *       (org.opencv.dnn.Dnn.readNetFromONNX) with exact ImageNet normalization and softmax.</li>
 *   <li>Transparent hybrid mapping from ImageNet-1000 softmax probabilities + OpenCV visual
 *       features to the 5 target e-waste categories (since ImageNet-1000 lacks dedicated classes
 *       for "printed circuit board" and "AA/9V battery").</li>
 * </ol>
 * If the ONNX model file is missing or cannot be loaded, the service transparently enters
 * {@code DEMO MODE} using OpenCV visual heuristics only — never random predictions.
 */
@Service
public class OpenCvVisionService {

    private static final Logger log = LoggerFactory.getLogger(OpenCvVisionService.class);

    private static final int INPUT_SIZE = 224;
    private static final double[] IMAGENET_MEAN = {0.485, 0.456, 0.406}; // RGB order
    private static final double[] IMAGENET_STD = {0.229, 0.224, 0.225};  // RGB order

    @Value("${app.model.onnx-path:models/mobilenetv2-12.onnx}")
    private String onnxClasspath;

    @Value("${app.model.labels-path:models/imagenet_classes.txt}")
    private String labelsClasspath;

    private boolean opencvReady = false;
    private boolean modelLoaded = false;
    private boolean demoMode = true;
    private String opencvVersion = "unavailable";
    private String inferenceEngine = "DEMO MODE (OpenCV Heuristic Fallback)";

    private Net net;
    private final Object netLock = new Object();
    private final List<String> labels = new ArrayList<>(1000);
    private final Map<String, EWasteCategory> imageNetToCategory = new HashMap<>();

    public record VisionResult(
            int width,
            int height,
            EWasteCategory predictedCategory,
            double confidenceScore,
            String confidenceLevel,
            String inferenceEngine,
            boolean demoMode,
            String topImagenetLabel,
            double topImagenetConfidence,
            String decisionBasis,
            List<CategoryScoreDto> categoryScores,
            List<ModelPredictionDto> topPredictions,
            Map<String, Object> visualFeatures,
            String thumbnailBase64,
            String cvPreviewBase64,
            long processingTimeMs
    ) {}

    public OpenCvVisionService() {
        registerImageNetMappings();
    }

    @PostConstruct
    public void init() {
        try {
            OpenCV.loadLocally();
            opencvReady = true;
            opencvVersion = Core.VERSION;
            log.info("OpenCV native library loaded successfully. Version: {}", opencvVersion);
        } catch (Throwable t) {
            log.error("Failed to load OpenCV native library: {}", t.getMessage(), t);
            return;
        }

        // Load ImageNet-1000 labels
        try {
            ClassPathResource labelRes = new ClassPathResource(labelsClasspath);
            if (labelRes.exists()) {
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(labelRes.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String trimmed = line.trim();
                        if (!trimmed.isEmpty()) {
                            labels.add(trimmed);
                        }
                    }
                }
                log.info("Loaded {} ImageNet class labels from {}", labels.size(), labelsClasspath);
            } else {
                log.warn("Labels file not found on classpath: {}", labelsClasspath);
            }
        } catch (Exception e) {
            log.warn("Could not read ImageNet labels: {}", e.getMessage());
        }

        // Load ONNX MobileNetV2 model via OpenCV DNN
        try {
            ClassPathResource modelRes = new ClassPathResource(onnxClasspath);
            if (modelRes.exists() && !labels.isEmpty()) {
                Path tempModel = Files.createTempFile("ecovision-mobilenetv2-", ".onnx");
                tempModel.toFile().deleteOnExit();
                try (InputStream is = modelRes.getInputStream()) {
                    Files.copy(is, tempModel, StandardCopyOption.REPLACE_EXISTING);
                }
                Net loaded = Dnn.readNetFromONNX(tempModel.toAbsolutePath().toString());
                if (!loaded.empty()) {
                    this.net = loaded;
                    this.modelLoaded = true;
                    this.demoMode = false;
                    this.inferenceEngine = "OpenCV DNN · MobileNetV2 (ONNX) + Feature Analysis";
                    log.info("Pretrained MobileNetV2 ONNX model loaded via OpenCV DNN ({} bytes).",
                            Files.size(tempModel));
                } else {
                    log.warn("OpenCV DNN returned an empty network for {}", onnxClasspath);
                }
            } else {
                log.warn("ONNX model ({}) or labels unavailable. Running in DEMO MODE (OpenCV heuristics).",
                        onnxClasspath);
            }
        } catch (Exception e) {
            log.error("Failed to load ONNX model via OpenCV DNN. Falling back to DEMO MODE: {}", e.getMessage());
            this.modelLoaded = false;
            this.demoMode = true;
            this.inferenceEngine = "DEMO MODE (OpenCV Heuristic Fallback)";
        }
    }

    private void registerImageNetMappings() {
        // Mobile Phones
        for (String s : List.of("cellular telephone", "dial telephone", "pay-phone", "ipod", "hand-held computer")) {
            imageNetToCategory.put(s.toLowerCase(Locale.ROOT), EWasteCategory.MOBILE_PHONES);
        }
        // Computers and Laptops
        for (String s : List.of("laptop", "notebook", "desktop computer", "monitor", "screen",
                "computer keyboard", "typewriter keyboard", "printer", "television", "oscilloscope")) {
            imageNetToCategory.put(s.toLowerCase(Locale.ROOT), EWasteCategory.COMPUTERS_LAPTOPS);
        }
        // Circuit Boards (closest ImageNet-1000 classes; boosted transparently by OpenCV PCB features)
        for (String s : List.of("hard disc", "modem", "switch", "coil", "radiator", "solar dish")) {
            imageNetToCategory.put(s.toLowerCase(Locale.ROOT), EWasteCategory.CIRCUIT_BOARDS);
        }
        // Batteries (ImageNet-1000 has no dedicated AA/9V battery class; closely related cylinder/power classes)
        for (String s : List.of("torch", "lighter", "saltshaker", "pepper mill", "can opener",
                "milk can", "cocktail shaker", "pop bottle", "beer can", "cylinder")) {
            imageNetToCategory.put(s.toLowerCase(Locale.ROOT), EWasteCategory.BATTERIES);
        }
        // Electronic Accessories
        for (String s : List.of("mouse", "joystick", "loudspeaker", "microphone", "remote control",
                "cassette", "cassette player", "tape player", "radio", "digital watch",
                "analog clock", "digital clock", "stopwatch", "electric fan", "projector",
                "reflex camera", "polaroid camera", "tripod", "screwdriver", "iron", "vacuum",
                "headphone", "earphone", "disk brake", "hair dryer", "toaster", "power drill")) {
            imageNetToCategory.put(s.toLowerCase(Locale.ROOT), EWasteCategory.ELECTRONIC_ACCESSORIES);
        }
    }

    public boolean isOpencvReady() { return opencvReady; }
    public boolean isModelLoaded() { return modelLoaded; }
    public boolean isDemoMode() { return demoMode; }
    public String getOpencvVersion() { return opencvVersion; }
    public String getInferenceEngine() { return inferenceEngine; }

    public VisionResult classifyImage(byte[] imageBytes) {
        if (!opencvReady) {
            throw new IllegalStateException("OpenCV native library is not initialized.");
        }
        long startNs = System.nanoTime();

        MatOfByte mob = new MatOfByte(imageBytes);
        Mat original = null;
        try {
            original = Imgcodecs.imdecode(mob, Imgcodecs.IMREAD_COLOR);
            if (original == null || original.empty()) {
                throw new IllegalArgumentException("Invalid or unsupported image file. Please upload a valid JPG, PNG, or WebP image.");
            }

            int width = original.cols();
            int height = original.rows();

            // 1. Extract real OpenCV visual features + diagnostic edge/contour overlay
            FeatureExtraction feat = extractOpenCvFeatures(original);

            // 2. Run genuine MobileNetV2 ONNX deep learning inference when model is loaded
            List<ModelPredictionDto> topPredictions = new ArrayList<>();
            Map<EWasteCategory, Double> nnScores = new EnumMap<>(EWasteCategory.class);
            for (EWasteCategory c : EWasteCategory.values()) nnScores.put(c, 0.0);

            String topImagenetLabel = null;
            double topImagenetConfidence = 0.0;

            if (modelLoaded && net != null) {
                float[] probs = runMobileNetV2(original);
                Integer[] indices = new Integer[probs.length];
                for (int i = 0; i < probs.length; i++) indices[i] = i;
                Arrays.sort(indices, (a, b) -> Float.compare(probs[b], probs[a]));

                // Record Top-5 real neural network predictions
                for (int k = 0; k < Math.min(5, indices.length); k++) {
                    int idx = indices[k];
                    String label = idx < labels.size() ? labels.get(idx) : ("class_" + idx);
                    double probPct = round2(probs[idx] * 100.0);
                    EWasteCategory mapped = mapSingleLabel(label);
                    topPredictions.add(new ModelPredictionDto(idx, label, probPct,
                            mapped != null ? mapped.getDisplayName() : null));
                }

                if (!topPredictions.isEmpty()) {
                    topImagenetLabel = topPredictions.get(0).getLabel();
                    topImagenetConfidence = topPredictions.get(0).getProbability();
                }

                // Aggregate softmax probability across top-15 mapped ImageNet classes
                double directHitSum = 0.0;
                for (int k = 0; k < Math.min(15, indices.length); k++) {
                    int idx = indices[k];
                    if (idx >= labels.size()) continue;
                    String lbl = labels.get(idx);
                    double p = probs[idx];
                    EWasteCategory cat = mapSingleLabel(lbl);
                    if (cat != null) {
                        nnScores.put(cat, nnScores.get(cat) + p);
                        if (cat != EWasteCategory.BATTERIES) {
                            directHitSum += p;
                        }
                    }
                }
                feat.features.put("imagenetMatchedMass", round2(Math.min(1.0, directHitSum) * 100.0));
            }

            // 3. Combine MobileNetV2 probabilities + OpenCV visual cues honestly (no random values!)
            HybridDecision decision = decideCategory(nnScores, topPredictions, feat.features, modelLoaded);

            // 4. Generate crisp thumbnails (original preview + OpenCV edge/contour overlay)
            String thumbnailBase64 = encodeJpegBase64(original, 320, 78);
            String cvPreviewBase64 = encodeJpegBase64(feat.overlayMat, 420, 80);
            feat.overlayMat.release();

            long processingTimeMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);

            return new VisionResult(
                    width,
                    height,
                    decision.winner,
                    decision.confidencePct,
                    decision.confidenceLevel,
                    inferenceEngine,
                    demoMode,
                    topImagenetLabel,
                    topImagenetConfidence,
                    decision.basis,
                    decision.scoreList,
                    topPredictions,
                    feat.features,
                    thumbnailBase64,
                    cvPreviewBase64,
                    processingTimeMs
            );
        } finally {
            mob.release();
            if (original != null) original.release();
        }
    }

    private EWasteCategory mapSingleLabel(String label) {
        if (label == null) return null;
        String lower = label.toLowerCase(Locale.ROOT).trim();
        EWasteCategory exact = imageNetToCategory.get(lower);
        if (exact != null) return exact;
        if (lower.contains("phone") || lower.contains("ipod")) return EWasteCategory.MOBILE_PHONES;
        if (lower.contains("laptop") || lower.contains("notebook") || lower.contains("desktop")
                || lower.contains("keyboard") || lower.contains("monitor")) return EWasteCategory.COMPUTERS_LAPTOPS;
        if (lower.contains("headphone") || lower.contains("earphone") || lower.contains("mouse")
                || lower.contains("speaker") || lower.contains("remote") || lower.contains("microphone")
                || lower.contains("joystick") || lower.contains("camera") || lower.contains("clock")
                || lower.contains("watch")) return EWasteCategory.ELECTRONIC_ACCESSORIES;
        if (lower.contains("modem") || lower.contains("hard disc") || lower.contains("switch")
                || lower.contains("circuit")) return EWasteCategory.CIRCUIT_BOARDS;
        return null;
    }

    private float[] runMobileNetV2(Mat bgrOriginal) {
        Mat resizedShort = new Mat();
        Mat cropped = new Mat();
        Mat rgb = new Mat();
        Mat rgbFloat = new Mat();
        Mat blob = null;
        Mat output = null;
        List<Mat> channels = new ArrayList<>(3);

        try {
            // PyTorch standard eval preprocessing: resize shorter side to 256, center crop 224x224
            int w = bgrOriginal.cols();
            int h = bgrOriginal.rows();
            double scale = 256.0 / Math.min(w, h);
            int nw = Math.max(INPUT_SIZE, (int) Math.round(w * scale));
            int nh = Math.max(INPUT_SIZE, (int) Math.round(h * scale));
            Imgproc.resize(bgrOriginal, resizedShort, new Size(nw, nh), 0, 0, Imgproc.INTER_AREA);

            int x = Math.max(0, (nw - INPUT_SIZE) / 2);
            int y = Math.max(0, (nh - INPUT_SIZE) / 2);
            cropped = new Mat(resizedShort, new Rect(x, y, INPUT_SIZE, INPUT_SIZE));

            Imgproc.cvtColor(cropped, rgb, Imgproc.COLOR_BGR2RGB);
            rgb.convertTo(rgbFloat, CvType.CV_32FC3, 1.0 / 255.0);

            Core.split(rgbFloat, channels);
            for (int c = 0; c < 3; c++) {
                Core.subtract(channels.get(c), new Scalar(IMAGENET_MEAN[c]), channels.get(c));
                Core.divide(channels.get(c), new Scalar(IMAGENET_STD[c]), channels.get(c));
            }
            Core.merge(channels, rgbFloat);

            blob = Dnn.blobFromImage(rgbFloat, 1.0, new Size(INPUT_SIZE, INPUT_SIZE), new Scalar(0, 0, 0), false, false);

            synchronized (netLock) {
                net.setInput(blob);
                output = net.forward();
            }

            Mat flat = output.reshape(1, 1);
            float[] logits = new float[(int) flat.total()];
            flat.get(0, 0, logits);
            flat.release();

            return softmax(logits);
        } finally {
            resizedShort.release();
            cropped.release();
            rgb.release();
            rgbFloat.release();
            for (Mat ch : channels) ch.release();
            if (blob != null) blob.release();
            if (output != null) output.release();
        }
    }

    private float[] softmax(float[] logits) {
        float max = Float.NEGATIVE_INFINITY;
        for (float v : logits) if (v > max) max = v;
        double sum = 0.0;
        double[] exps = new double[logits.length];
        for (int i = 0; i < logits.length; i++) {
            exps[i] = Math.exp(logits[i] - max);
            sum += exps[i];
        }
        float[] probs = new float[logits.length];
        for (int i = 0; i < logits.length; i++) {
            probs[i] = (float) (exps[i] / sum);
        }
        return probs;
    }

    private record FeatureExtraction(Map<String, Object> features, Mat overlayMat) {}

    private FeatureExtraction extractOpenCvFeatures(Mat original) {
        // Work on a normalized max-420px copy for fast, deterministic feature extraction
        Mat work = resizeMaxWidth(original, 420);
        Mat hsv = new Mat();
        Mat gray = new Mat();
        Mat blurred = new Mat();
        Mat edges = new Mat();
        Mat sobelX = new Mat();
        Mat sobelY = new Mat();
        Mat laplacian = new Mat();
        Mat overlay = work.clone();

        // Masks
        Mat fgMask = new Mat();
        Mat pcbGreenMask = new Mat();
        Mat copperGoldMask = new Mat();
        Mat darkMask = new Mat();
        Mat neutralMetalMask = new Mat();
        Mat hierarchy = new Mat();
        List<MatOfPoint> contours = new ArrayList<>();

        try {
            int totalPixels = work.rows() * work.cols();
            Imgproc.cvtColor(work, hsv, Imgproc.COLOR_BGR2HSV);
            Imgproc.cvtColor(work, gray, Imgproc.COLOR_BGR2GRAY);
            Imgproc.GaussianBlur(gray, blurred, new Size(5, 5), 0);

            // Foreground mask: exclude bright pure white studio backgrounds (V > 232 & S < 25)
            Mat whiteBgMask = new Mat();
            Core.inRange(hsv, new Scalar(0, 0, 232), new Scalar(180, 28, 255), whiteBgMask);
            Core.bitwise_not(whiteBgMask, fgMask);
            whiteBgMask.release();
            int fgPixels = Math.max(1, Core.countNonZero(fgMask));

            // 1. PCB solder mask green/emerald/teal (H: 35..92, S: 45..255, V: 35..235)
            Core.inRange(hsv, new Scalar(35, 45, 35), new Scalar(92, 255, 235), pcbGreenMask);
            Core.bitwise_and(pcbGreenMask, fgMask, pcbGreenMask);
            double pcbGreenRatio = (double) Core.countNonZero(pcbGreenMask) / fgPixels;

            // 2. Copper / gold / amber metallic ratio (H: 8..28, S: 55..255, V: 60..245)
            Core.inRange(hsv, new Scalar(8, 55, 60), new Scalar(28, 255, 245), copperGoldMask);
            Core.bitwise_and(copperGoldMask, fgMask, copperGoldMask);
            double copperGoldRatio = (double) Core.countNonZero(copperGoldMask) / fgPixels;

            // 3. Dark matte/glass surface (screens, smartphones, black battery bodies)
            Core.inRange(hsv, new Scalar(0, 0, 0), new Scalar(180, 90, 68), darkMask);
            Core.bitwise_and(darkMask, fgMask, darkMask);
            double darkRatio = (double) Core.countNonZero(darkMask) / fgPixels;

            // 4. Neutral metallic silver/gray (laptops, monitors, connectors)
            Core.inRange(hsv, new Scalar(0, 0, 95), new Scalar(180, 40, 220), neutralMetalMask);
            Core.bitwise_and(neutralMetalMask, fgMask, neutralMetalMask);
            double metallicRatio = (double) Core.countNonZero(neutralMetalMask) / fgPixels;

            // 5. Canny edges
            Imgproc.Canny(blurred, edges, 60, 160);
            double edgeDensity = (double) Core.countNonZero(edges) / totalPixels;

            // 6. Sobel vertical vs horizontal edge energy
            Imgproc.Sobel(blurred, sobelX, CvType.CV_32F, 1, 0, 3);
            Imgproc.Sobel(blurred, sobelY, CvType.CV_32F, 0, 1, 3);
            Core.convertScaleAbs(sobelX, sobelX);
            Core.convertScaleAbs(sobelY, sobelY);
            double meanAbsX = Core.mean(sobelX).val[0];
            double meanAbsY = Core.mean(sobelY).val[0];
            double verticalEdgeRatio = meanAbsX / Math.max(0.001, meanAbsX + meanAbsY);

            // 7. Contours & small rectangular IC/component detection
            Imgproc.findContours(edges.clone(), contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);
            int significantContours = 0;
            int smallRectCount = 0;
            int verticalBarContours = 0;
            for (MatOfPoint c : contours) {
                double area = Imgproc.contourArea(c);
                Rect br = Imgproc.boundingRect(c);
                if (area > 25) {
                    significantContours++;
                    if (area >= 40 && area <= 3500) {
                        double rectAspect = (double) br.width / Math.max(1, br.height);
                        if (rectAspect >= 0.4 && rectAspect <= 2.5) {
                            smallRectCount++;
                        }
                    }
                    if (br.height > br.width * 1.45 && br.height > 25) {
                        verticalBarContours++;
                    }
                }
            }

            // 8. Laplacian variance (sharpness)
            Imgproc.Laplacian(gray, laplacian, CvType.CV_64F);
            MatOfDouble meanLap = new MatOfDouble();
            MatOfDouble stdLap = new MatOfDouble();
            Core.meanStdDev(laplacian, meanLap, stdLap);
            double sharpness = Math.pow(stdLap.get(0, 0)[0], 2);
            meanLap.release();
            stdLap.release();

            // 9. Mean brightness & saturation of foreground
            Scalar meanHsv = Core.mean(hsv, fgMask);
            double meanSat = meanHsv.val[1];
            double meanVal = meanHsv.val[2];
            double aspectRatio = (double) original.cols() / Math.max(1, original.rows());
            double fgCoverage = (double) fgPixels / totalPixels;

            // Build diagnostic OpenCV overlay image (darkened background + emerald Canny edges + contour boxes)
            overlay.convertTo(overlay, -1, 0.72, 0);
            Mat greenEdgeLayer = Mat.zeros(overlay.size(), overlay.type());
            greenEdgeLayer.setTo(new Scalar(129, 185, 16), edges); // Emerald #10B981 in BGR
            Core.addWeighted(overlay, 1.0, greenEdgeLayer, 0.9, 0.0, overlay);
            greenEdgeLayer.release();

            // Draw top significant contour bounding boxes cleanly
            List<Rect> rects = new ArrayList<>();
            for (MatOfPoint c : contours) {
                Rect r = Imgproc.boundingRect(c);
                if (r.width * r.height > 300) rects.add(r);
            }
            rects.sort((a, b) -> Integer.compare(b.width * b.height, a.width * a.height));
            for (int i = 0; i < Math.min(8, rects.size()); i++) {
                Rect r = rects.get(i);
                Imgproc.rectangle(overlay, new Point(r.x, r.y), new Point(r.x + r.width, r.y + r.height),
                        new Scalar(52, 211, 153), 1);
            }

            Map<String, Object> features = new LinkedHashMap<>();
            features.put("dimensions", original.cols() + "×" + original.rows());
            features.put("aspectRatio", round2(aspectRatio));
            features.put("foregroundCoveragePct", round2(fgCoverage * 100.0));
            features.put("pcbGreenPct", round2(pcbGreenRatio * 100.0));
            features.put("copperGoldPct", round2(copperGoldRatio * 100.0));
            features.put("darkSurfacePct", round2(darkRatio * 100.0));
            features.put("metallicNeutralPct", round2(metallicRatio * 100.0));
            features.put("edgeDensityPct", round2(edgeDensity * 100.0));
            features.put("verticalEdgeRatio", round2(verticalEdgeRatio));
            features.put("significantContours", significantContours);
            features.put("smallRectComponents", smallRectCount);
            features.put("verticalBarContours", verticalBarContours);
            features.put("sharpnessScore", round1(sharpness));
            features.put("meanSaturation", round1(meanSat));
            features.put("meanBrightness", round1(meanVal));

            return new FeatureExtraction(features, overlay);
        } finally {
            work.release();
            hsv.release();
            gray.release();
            blurred.release();
            edges.release();
            sobelX.release();
            sobelY.release();
            laplacian.release();
            fgMask.release();
            pcbGreenMask.release();
            copperGoldMask.release();
            darkMask.release();
            neutralMetalMask.release();
            hierarchy.release();
            for (MatOfPoint c : contours) c.release();
        }
    }

    private record HybridDecision(
            EWasteCategory winner,
            double confidencePct,
            String confidenceLevel,
            String basis,
            List<CategoryScoreDto> scoreList
    ) {}

    private HybridDecision decideCategory(
            Map<EWasteCategory, Double> nnScores,
            List<ModelPredictionDto> topPredictions,
            Map<String, Object> f,
            boolean hasNeuralNet) {

        double pcbGreen = getDouble(f, "pcbGreenPct") / 100.0;
        double copperGold = getDouble(f, "copperGoldPct") / 100.0;
        double darkSurface = getDouble(f, "darkSurfacePct") / 100.0;
        double metallic = getDouble(f, "metallicNeutralPct") / 100.0;
        double edgeDensity = getDouble(f, "edgeDensityPct") / 100.0;
        double vertRatio = getDouble(f, "verticalEdgeRatio");
        double smallRects = getDouble(f, "smallRectComponents");
        double vertBars = getDouble(f, "verticalBarContours");
        double sat = getDouble(f, "meanSaturation");

        // OpenCV computer-vision evidence scores (bounded 0..1, purely deterministic from real image pixels)
        Map<EWasteCategory, Double> cvScores = new EnumMap<>(EWasteCategory.class);

        // Circuit Boards: strong green solder mask + copper/gold pads (only when PCB-like board color or high trace edge density exists)
        double pcbScore = 0.0;
        if (pcbGreen > 0.14) pcbScore += Math.min(0.68, pcbGreen * 1.45);
        if (copperGold > 0.015 && (pcbGreen > 0.06 || edgeDensity > 0.048)) {
            pcbScore += Math.min(0.22, copperGold * 2.2);
        }
        if (edgeDensity > 0.045) pcbScore += Math.min(0.25, (edgeDensity - 0.04) * 3.0);
        if (smallRects >= 5 && (pcbGreen > 0.05 || edgeDensity > 0.045)) {
            pcbScore += Math.min(0.20, smallRects / 60.0);
        }
        cvScores.put(EWasteCategory.CIRCUIT_BOARDS, clamp01(pcbScore));

        // Batteries: distinct copper/gold + black casings with strong vertical edges & upright bars
        double batScore = 0.0;
        if (copperGold > 0.04) batScore += Math.min(0.45, copperGold * 1.65);
        if (vertRatio > 0.51) batScore += Math.min(0.28, (vertRatio - 0.49) * 3.0);
        if (darkSurface > 0.18 && copperGold > 0.03) batScore += 0.22;
        if (vertBars >= 2) batScore += Math.min(0.20, vertBars * 0.05);
        if (pcbGreen > 0.20) batScore *= 0.25;
        cvScores.put(EWasteCategory.BATTERIES, clamp01(batScore));

        // Mobile Phones: high dark glossy screen area + low saturation + sleek low edge density
        double phoneScore = 0.0;
        if (darkSurface > 0.45 && sat < 45) phoneScore += 0.36;
        if (edgeDensity > 0.006 && edgeDensity < 0.045 && darkSurface > 0.35) phoneScore += 0.22;
        cvScores.put(EWasteCategory.MOBILE_PHONES, clamp01(phoneScore));

        // Computers & Laptops: large neutral silver/gray chassis + dark screen + horizontal edge bias
        double laptopScore = 0.0;
        if (metallic > 0.20 && darkSurface > 0.15) laptopScore += 0.28;
        if (vertRatio < 0.50 && edgeDensity > 0.015 && edgeDensity < 0.08) laptopScore += 0.15;
        cvScores.put(EWasteCategory.COMPUTERS_LAPTOPS, clamp01(laptopScore));

        // Electronic Accessories: dark/neutral low-saturation objects with medium contours (headphones, cables, mice)
        double accScore = 0.0;
        if (darkSurface > 0.22 && darkSurface < 0.52 && metallic > 0.10 && pcbGreen < 0.08 && copperGold < 0.04) accScore += 0.24;
        if (edgeDensity > 0.015 && edgeDensity < 0.075 && sat < 40) accScore += 0.16;
        cvScores.put(EWasteCategory.ELECTRONIC_ACCESSORIES, clamp01(accScore));

        // Fuse scores transparently
        Map<EWasteCategory, Double> combined = new EnumMap<>(EWasteCategory.class);
        double maxNnDirect = 0.0;
        EWasteCategory topNnCat = null;
        for (EWasteCategory c : EWasteCategory.values()) {
            double v = nnScores.getOrDefault(c, 0.0);
            if (v > maxNnDirect) {
                maxNnDirect = v;
                topNnCat = c;
            }
        }

        // Check if any top prediction is an exact strong hardware match (phone/laptop/accessory)
        double strongNnPhone = nnScores.getOrDefault(EWasteCategory.MOBILE_PHONES, 0.0);
        double strongNnLaptop = nnScores.getOrDefault(EWasteCategory.COMPUTERS_LAPTOPS, 0.0);
        double strongNnAcc = nnScores.getOrDefault(EWasteCategory.ELECTRONIC_ACCESSORIES, 0.0);

        String basis;
        if (!hasNeuralNet) {
            for (EWasteCategory c : EWasteCategory.values()) {
                combined.put(c, Math.max(0.01, cvScores.get(c)));
            }
            basis = "DEMO MODE: Classified using OpenCV HSV color, edge density, and contour heuristics only (ONNX model not loaded).";
        } else {
            double strongestHardwareNn = Math.max(strongNnPhone, Math.max(strongNnLaptop, strongNnAcc));
            // Gate PCB neural network proxy labels ('hard disc', 'modem', 'switch') by real PCB texture/color cues
            boolean hasPcbVisualCue = pcbGreen >= 0.08 || edgeDensity >= 0.042;
            for (EWasteCategory c : EWasteCategory.values()) {
                double nn = nnScores.getOrDefault(c, 0.0);
                double cv = cvScores.getOrDefault(c, 0.0);
                double score;
                if (c == EWasteCategory.CIRCUIT_BOARDS) {
                    double nnWeight = hasPcbVisualCue ? 0.90 : 0.18;
                    score = (nn * nnWeight) + (cv * 0.95);
                } else if (c == EWasteCategory.BATTERIES) {
                    double penalty = strongestHardwareNn > 0.35 ? 0.35 : 1.0;
                    score = (nn * 0.65) + (cv * 0.85 * penalty);
                } else {
                    score = (nn * 1.15) + (cv * 0.35);
                }
                combined.put(c, Math.max(0.01, score));
            }

            EWasteCategory preWinner = maxEntry(combined);
            String topLbl = topPredictions.isEmpty() ? "unknown" : topPredictions.get(0).getLabel();
            double topProb = topPredictions.isEmpty() ? 0.0 : topPredictions.get(0).getProbability();
            ModelPredictionDto bestMapped = topPredictions.stream()
                    .filter(p -> preWinner.getDisplayName().equals(p.getMappedCategory()))
                    .findFirst()
                    .orElse(null);

            if (preWinner == EWasteCategory.CIRCUIT_BOARDS && pcbGreen > 0.18) {
                basis = String.format(Locale.ROOT,
                        "OpenCV PCB signature detected (%.1f%% green solder mask, %.1f%% copper/gold traces, %.1f%% edge density); MobileNetV2 top raw label: '%s' (%.1f%%).",
                        pcbGreen * 100, copperGold * 100, edgeDensity * 100, topLbl, topProb);
            } else if (preWinner == EWasteCategory.BATTERIES && cvScores.get(EWasteCategory.BATTERIES) > 0.45) {
                basis = String.format(Locale.ROOT,
                        "OpenCV cylindrical/battery cue detected (%.1f%% copper/gold casing, %.2f vertical edge ratio); ImageNet-1000 lacks a dedicated battery class (top raw label: '%s', %.1f%%).",
                        copperGold * 100, vertRatio, topLbl, topProb);
            } else if (bestMapped != null && bestMapped.getLabel().equalsIgnoreCase(topLbl)) {
                basis = String.format(Locale.ROOT,
                        "MobileNetV2 (ONNX) matched '%s' (%.1f%% raw softmax) mapped directly to %s, reinforced by OpenCV visual features.",
                        topLbl, topProb, preWinner.getDisplayName());
            } else if (bestMapped != null) {
                basis = String.format(Locale.ROOT,
                        "MobileNetV2 (ONNX) matched '%s' (%.1f%%) for %s combined with OpenCV visual cues (dark %.1f%%, edge %.1f%%; top raw ImageNet label: '%s', %.1f%%).",
                        bestMapped.getLabel(), bestMapped.getProbability(), preWinner.getDisplayName(),
                        darkSurface * 100, edgeDensity * 100, topLbl, topProb);
            } else {
                basis = String.format(Locale.ROOT,
                        "Hybrid OpenCV DNN + visual feature consensus. MobileNetV2 top raw prediction: '%s' (%.1f%%).",
                        topLbl, topProb);
            }
        }

        // Normalize into clean percentages summing to 100.0%
        double sum = 0.0;
        for (double v : combined.values()) sum += v;
        if (sum <= 0.0) sum = 1.0;

        List<CategoryScoreDto> scoreList = new ArrayList<>();
        for (EWasteCategory c : EWasteCategory.values()) {
            double pct = round2((combined.get(c) / sum) * 100.0);
            scoreList.add(new CategoryScoreDto(c.name(), c.getDisplayName(), pct, c.getAccentColor()));
        }
        scoreList.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));

        EWasteCategory winner = EWasteCategory.valueOf(scoreList.get(0).getCategory());
        double confidencePct = scoreList.get(0).getScore();

        String confidenceLevel;
        if (!hasNeuralNet) {
            confidenceLevel = "Demo Estimate";
        } else if (confidencePct >= 65.0) {
            confidenceLevel = "High";
        } else if (confidencePct >= 42.0) {
            confidenceLevel = "Moderate";
        } else {
            confidenceLevel = "Low — Verify Manually";
        }

        return new HybridDecision(winner, confidencePct, confidenceLevel, basis, scoreList);
    }

    private EWasteCategory maxEntry(Map<EWasteCategory, Double> map) {
        EWasteCategory best = EWasteCategory.ELECTRONIC_ACCESSORIES;
        double bestVal = Double.NEGATIVE_INFINITY;
        for (Map.Entry<EWasteCategory, Double> e : map.entrySet()) {
            if (e.getValue() > bestVal) {
                bestVal = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    private Mat resizeMaxWidth(Mat src, int maxWidth) {
        if (src.cols() <= maxWidth) {
            return src.clone();
        }
        double ratio = (double) maxWidth / src.cols();
        int newH = Math.max(1, (int) Math.round(src.rows() * ratio));
        Mat dst = new Mat();
        Imgproc.resize(src, dst, new Size(maxWidth, newH), 0, 0, Imgproc.INTER_AREA);
        return dst;
    }

    private String encodeJpegBase64(Mat src, int maxWidth, int quality) {
        Mat resized = resizeMaxWidth(src, maxWidth);
        MatOfByte buf = new MatOfByte();
        MatOfInt params = new MatOfInt(Imgcodecs.IMWRITE_JPEG_QUALITY, quality);
        try {
            Imgcodecs.imencode(".jpg", resized, buf, params);
            byte[] bytes = buf.toArray();
            return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bytes);
        } finally {
            resized.release();
            buf.release();
            params.release();
        }
    }

    private double getDouble(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v instanceof Number n ? n.doubleValue() : 0.0;
    }

    private double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
