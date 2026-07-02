package com.example.diplom.controller;

import com.example.diplom.dto.FileResponse;
import com.example.diplom.dto.RenameFileRequest;
import com.example.diplom.service.FileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class FileController {
    private final FileService fileService;

    @GetMapping("/list")
    public ResponseEntity<List<FileResponse>> listFiles(@RequestHeader("auth-token") String token,
                                                        @RequestParam(defaultValue = "10") int limit) {
        List<FileResponse> files = fileService.listFiles(token, limit);
        return ResponseEntity.ok(files);
    }

    @PostMapping("/file")
    public ResponseEntity<Void> uploadFile(@RequestHeader("auth-token") String token,
                                           @RequestParam("filename") String filename,
                                           @RequestPart("file") MultipartFile file) {
        fileService.uploadFiles(token, filename, file);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/file")
    public ResponseEntity<Void> deleteFile(@RequestHeader("auth-token") String token,
                                           @RequestParam String filename) {
        fileService.deleteFile(token, filename);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/file")
    public ResponseEntity<byte[]> downloadFile(@RequestHeader("auth-token") String token,
                                               @RequestParam String filename) {
        byte[] fileData = fileService.downloadFile(token, filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(fileData);
    }

    @PutMapping("/file")
    public ResponseEntity<Void> renameFile(@RequestHeader("auth-token") String token,
                                           @RequestParam String filename,
                                           @Valid @RequestBody RenameFileRequest request) {
        fileService.renameFile(token, filename, request.getName());
        return ResponseEntity.ok().build();
    }
}
