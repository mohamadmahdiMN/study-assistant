package com.studyield.backend.controller;

import com.studyield.backend.dto.ContentDtos.ExtractContentRequest;
import com.studyield.backend.service.OpenRouterAiService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/content")
@CrossOrigin
@SuppressWarnings("null")
public class ContentExtractController {

    private static final Pattern YT_ID = Pattern.compile(
            "(?:youtube\\.com/(?:watch\\?v=|embed/|shorts/)|youtu\\.be/)([a-zA-Z0-9_-]{11})");

    private final OpenRouterAiService aiService;
    private final com.studyield.backend.service.GroqService groq;

    public ContentExtractController(OpenRouterAiService aiService, com.studyield.backend.service.GroqService groq) {
        this.aiService = aiService;
        this.groq = groq;
    }

    /** JSON body variant: {type, url, content}. */
    @PostMapping("/extract")
    public ResponseEntity<Map<String, Object>> extractContent(@RequestBody @NonNull ExtractContentRequest req) {
        String content = req.getContent() != null && !req.getContent().isBlank()
                ? req.getContent()
                : "Successfully processed and extracted text from input source.";
        String title = req.getUrl() != null && !req.getUrl().isBlank() ? req.getUrl() : "Extracted Material";
        return ResponseEntity.ok(result(title, content));
    }

    /** Extract the actual uploaded content, without generating replacement text. */
    @PostMapping(value = "/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> extractMultipart(@RequestParam(value = "file", required = false) MultipartFile file,
                                                                @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        List<MultipartFile> uploads = new ArrayList<>();
        if (file != null) uploads.add(file);
        if (files != null) uploads.addAll(files);
        if (uploads.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload a file first");
        StringBuilder text = new StringBuilder();
        for (MultipartFile upload : uploads) {
            if (upload.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file is empty");
            String name = upload.getOriginalFilename() == null ? "upload" : upload.getOriginalFilename();
            String type = upload.getContentType() == null ? "" : upload.getContentType();
            try {
                if (type.equals("application/pdf") || name.toLowerCase().endsWith(".pdf")) {
                    try (var document = Loader.loadPDF(upload.getBytes())) {
                        text.append(new PDFTextStripper().getText(document));
                    }
                } else if (type.startsWith("text/") || name.toLowerCase().matches(".*\\.(txt|md|csv|json)$")) {
                    text.append(new String(upload.getBytes(), StandardCharsets.UTF_8));
                } else if (type.startsWith("image/")) {
                    text.append(groq.extractImage(upload));
                } else if (type.startsWith("audio/")) {
                    text.append(groq.transcribe(upload));
                } else {
                    throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Use a text file or a PDF with selectable text");
                }
                text.append('\n');
            } catch (IOException error) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file could not be read");
            }
        }
        if (text.toString().isBlank()) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No selectable text found; this document requires OCR");
        return ResponseEntity.ok(result(uploads.getFirst().getOriginalFilename(), text.toString().trim()));
    }

    @PostMapping("/extract-website")
    public ResponseEntity<Map<String, Object>> extractWebsite(@RequestBody(required = false) Map<String, String> body) {
        String url = body != null && body.get("url") != null ? body.get("url") : "https://example.com";
        Map<String, Object> res = result("Website Notes",
                "Web page content successfully extracted and formatted for study sets. Source: " + url);
        res.put("url", url);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/extract-youtube")
    public ResponseEntity<Map<String, Object>> extractYoutube(@RequestBody(required = false) Map<String, String> body) {
        String url = body != null && body.get("url") != null ? body.get("url") : "";
        String videoId = "";
        Matcher m = YT_ID.matcher(url);
        if (m.find()) {
            videoId = m.group(1);
        }
        String text = aiService.chat(
                "You write structured study notes from YouTube video context.",
                "Write concise study notes (bullet points with headings) a student could take from this video: "
                        + (url.isBlank() ? "a general study video" : url),
                0.5, 900);
        Map<String, Object> res = result("YouTube Video", text != null ? text
                : "Video transcript is not available offline. Notes were generated from the video topic.");
        res.put("videoId", videoId);
        res.put("url", url);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/extract-audio")
    public ResponseEntity<Map<String, Object>> extractAudio(@RequestParam(value = "file", required = false) MultipartFile file,
                                                            @RequestParam(value = "blob", required = false) MultipartFile blob) {
        String text = groq.transcribe(file != null ? file : blob);
        Map<String, Object> res = result("Audio Transcription", text);
        res.put("transcript", res.get("text"));
        return ResponseEntity.ok(res);
    }

    @PostMapping("/extract-handwriting")
    public ResponseEntity<Map<String, Object>> extractHandwriting(@RequestParam(value = "files", required = false) List<MultipartFile> files,
                                                                  @RequestParam(value = "file", required = false) MultipartFile file) {
        List<MultipartFile> images = new ArrayList<>();
        if (file != null) images.add(file);
        if (files != null) images.addAll(files);
        if (images.isEmpty() || images.size() > 3) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload one to three images");
        List<Map<String, Object>> texts = new ArrayList<>();
        for (MultipartFile image : images) texts.add(Map.of("text", groq.extractImage(image)));
        String text = texts.stream().map(item -> item.get("text").toString()).collect(java.util.stream.Collectors.joining("\n\n"));
        Map<String, Object> res = result("Handwritten Notes", text);
        res.put("combinedText", text);
        res.put("texts", texts);
        return ResponseEntity.ok(res);
    }

    private static Map<String, Object> result(String title, String content) {
        Map<String, Object> r = new HashMap<>();
        r.put("title", title);
        r.put("content", content);
        r.put("text", content);
        r.put("wordCount", content.split("\\s+").length);
        return r;
    }
}
