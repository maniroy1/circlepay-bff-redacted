package com.tapup.user_bff.controller;

import com.tapup.user_bff.service.BillParserService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Map;

@Hidden
@RestController
@RequestMapping("/api/v1/bills")
@RequiredArgsConstructor
@Slf4j
public class BillController {

    private final BillParserService billParserService;

    @PostMapping("/parse")
    public ResponseEntity<Map<String, String>> parseBill(
            @RequestParam String filePath,
            @RequestParam Long userId) {
        try {
            // Read file and convert to base64
            Path path = Paths.get(filePath);
            byte[] fileBytes = Files.readAllBytes(path);
            String base64Content = Base64.getEncoder().encodeToString(fileBytes);
            
            // Parse the bill
            Map<String, String> billInfo = billParserService.parseBill(base64Content, userId);
            return ResponseEntity.ok(billInfo);
        } catch (IOException e) {
            log.error("Error reading file: {}", filePath, e);
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error parsing bill", e);
            return ResponseEntity.internalServerError().build();
        }
    }
} 