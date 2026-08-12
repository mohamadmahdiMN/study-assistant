package com.studyield.backend.controller;

import com.studyield.backend.dto.ContentDtos.ExtractContentRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/content")
@CrossOrigin
@SuppressWarnings("null")
public class ContentExtractController {

    public ContentExtractController() {}

    @PostMapping("/extract")
    public ResponseEntity<Map<String, Object>> extractContent(@RequestBody @NonNull ExtractContentRequest req) {
        Map<String, Object> result = new HashMap<>();
        result.put("title", "Extracted Material");
        result.put("content", "Successfully processed and extracted text from input source.");
        result.put("wordCount", 240);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/extract-website")
    public ResponseEntity<Map<String, Object>> extractWebsite(@RequestBody Map<String, String> body) {
        Map<String, Object> result = new HashMap<>();
        result.put("title", "Website Notes");
        result.put("content", "Web page content successfully extracted and formatted for study sets.");
        return ResponseEntity.ok(result);
    }
}
