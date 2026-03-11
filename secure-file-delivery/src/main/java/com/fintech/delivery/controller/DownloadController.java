package com.fintech.delivery.controller;

import com.fintech.delivery.service.StatementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController @RequestMapping("/api/v1/download")
@RequiredArgsConstructor @Tag(name = "Download", description = "Secure file download endpoint")
public class DownloadController {
    private final StatementService statementService;

    @GetMapping("/{token}")
    @Operation(summary = "Download a statement using a secure time-limited token")
    public ResponseEntity<byte[]> download(@PathVariable String token, HttpServletRequest request) throws IOException {
        String ip = request.getRemoteAddr();
        StatementService.FileDownload result = statementService.processDownload(token, ip);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + result.filename() + "\"")
            .header(HttpHeaders.CONTENT_TYPE, result.contentType())
            .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate")
            .header("Pragma", "no-cache")
            .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(result.content().length))
            .body(result.content());
    }
}
