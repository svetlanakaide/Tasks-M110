package com.example.demo.controller;

import com.example.demo.dto.search.SearchResponse;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {
    private final SearchService searchService;

    @GetMapping
    public ResponseEntity<SearchResponse> search(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam("q") String query) {
        return ResponseEntity.ok(searchService.search(userDetails.getUser(), query));
    }
}
