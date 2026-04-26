package ru.otus.java.basic.webdiploma.controller;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
public class FileController {
    @PostMapping(value = "/convert", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> convert(@RequestParam("file") MultipartFile file) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);

            String rtf = "{\\rtf1\\ansi\n" + content + "\n}";

            byte[] result = rtf.getBytes(StandardCharsets.UTF_8);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"converted.rtf\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(result);

        } catch (Exception e) {
            throw new RuntimeException("Conversion failed");
        }
    }
}
