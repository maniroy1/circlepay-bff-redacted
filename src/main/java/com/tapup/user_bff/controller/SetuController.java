package com.tapup.user_bff.controller;

import com.tapup.user_bff.dto.setu.biller.SetuBillerListResponse;
import com.tapup.user_bff.dto.setu.category.SetuCategoryListResponse;
import com.tapup.user_bff.service.SetuService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/setu")
@RequiredArgsConstructor
public class SetuController {

    private final SetuService setuService;

    @Hidden
    @GetMapping("/categories")
    public ResponseEntity<SetuCategoryListResponse> getCategories() {
        return ResponseEntity.ok(null);
        //return ResponseEntity.ok(setuService.getCategories());
    }

    @Hidden
    @GetMapping("/billers")
    public ResponseEntity<SetuBillerListResponse> getBillers(
            @RequestParam String category) {
        Map<String, String > billerParams = new HashMap<>();
        billerParams.put("categoryName", category);
        return ResponseEntity.ok(setuService.getBillers(billerParams, "/api/v2/bbps/billers"));
    }
} 