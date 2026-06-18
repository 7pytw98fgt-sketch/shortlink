package com.shortlink.controller;

import com.shortlink.dto.ApiResponse;
import com.shortlink.dto.CreateShortLinkRequest;
import com.shortlink.dto.ShortLinkResponse;
import com.shortlink.service.ShortLinkService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
public class ShortLinkController {

    private final ShortLinkService shortLinkService;

    public ShortLinkController(ShortLinkService shortLinkService) {
        this.shortLinkService = shortLinkService;
    }

    @PostMapping("/api/short-links")
    public ApiResponse<ShortLinkResponse> createShortLink(@Valid @RequestBody CreateShortLinkRequest request) {
        return ApiResponse.success(shortLinkService.create(request.getUrl(), request.getExpireDays()));
    }

    @GetMapping("/{shortCode:[0-9a-zA-Z]{1,16}}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode, HttpServletRequest request) {
        var shortLink = shortLinkService.resolve(shortCode);
        shortLinkService.recordClick(shortCode,
                request.getHeader("X-Forwarded-For") != null
                        ? request.getHeader("X-Forwarded-For").split(",")[0].trim()
                        : request.getRemoteAddr(),
                request.getHeader("User-Agent"),
                request.getHeader("Referer"));
        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(URI.create(shortLink.getOriginalUrl()));
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }

    @GetMapping("/api/short-links/{shortCode}")
    public ApiResponse<ShortLinkResponse> getInfo(@PathVariable String shortCode) {
        var entity = shortLinkService.resolve(shortCode);
        return ApiResponse.success(shortLinkService.toResponse(entity));
    }
}
