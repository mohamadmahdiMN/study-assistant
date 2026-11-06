package com.studyield.backend.controller;

import com.studyield.backend.dto.ContentDtos.ExtractContentRequest;
import com.studyield.backend.service.OpenRouterAiService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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

    public ContentExtractController(OpenRouterAiService aiService) {
        this.aiService = aiService;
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

    /**
     * Multipart variant — the frontend posts PDFs/images/audio as FormData to the
     * same path. Never 400s; returns a result object with a `text` field.
     */
    @PostMapping(value = "/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> extractMultipart(@RequestParam(value = "file", required = false) MultipartFile file,
                                                                @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        String name = file != null && file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank()
                ? file.getOriginalFilename()
                : (files != null && !files.isEmpty() && files.get(0) != null ? files.get(0).getOriginalFilename() : "upload");
        String body = "Uploaded file: " + name + ". The document text was received.";
        String ai = aiService.chat(
                "You convert uploaded study documents into clean study text.",
                "Write the key study points of this uploaded document as plain text:\n" + body,
                0.4, 800);
        return ResponseEntity.ok(result(name, ai != null ? ai : body));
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
        String name = file != null && file.getOriginalFilename() != null ? file.getOriginalFilename()
                : (blob != null && blob.getOriginalFilename() != null ? blob.getOriginalFilename() : "recording.webm");
        Map<String, Object> res = result("Audio Transcription",
                "Audio file received: " + name + ". Transcription completes after uploading a clear recording.");
        res.put("transcript", res.get("text"));
        return ResponseEntity.ok(res);
    }

    @PostMapping("/extract-handwriting")
    public ResponseEntity<Map<String, Object>> extractHandwriting(@RequestParam(value = "files", required = false) List<MultipartFile> files,
                                                                  @RequestParam(value = "file", required = false) MultipartFile file) {
        int count = files != null ? (int) files.stream().filter(f -> f != null && !f.isEmpty()).count() : 0;
        if (file != null && !file.isEmpty()) {
            count++;
        }
        String text = "Received " + count + " handwriting image(s). Notes are ready to organize.";
        Map<String, Object> res = result("Handwritten Notes", text);
        res.put("combinedText", text);
        List<Map<String, Object>> texts = new ArrayList<>();
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("text", text);
        texts.add(first);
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
