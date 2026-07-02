package com.example.diplom.service;

import com.example.diplom.config.StorageProperties;
import com.example.diplom.dto.FileResponse;
import com.example.diplom.entity.FileEntity;
import com.example.diplom.entity.User;
import com.example.diplom.exception.BadRequestException;
import com.example.diplom.repository.FileRepository;
import com.example.diplom.repository.TokenRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileService {
    private final FileRepository fileRepository;
    private final TokenRepository tokenRepository;
    private final StorageProperties storageProperties;
    private Path storageLocation;

    @PostConstruct
    public void init() {
        storageLocation = Paths.get(storageProperties.location());
        try {
            Files.createDirectories(storageLocation);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось создать директорию для хранения файлов", e);
        }
    }

    private User getUserByToken(String token) {
        return tokenRepository.findByToken(token)
                .orElseThrow(() -> new BadRequestException("Неверный токен Пользователя!"))
                .getUser();
    }

    @Transactional
    public void uploadFiles(String token, String filename, MultipartFile file) {
        User user = getUserByToken(token);
        if (fileRepository.existsByUserAndFilename(user, filename)) {
            throw new BadRequestException("Файл с именем [" + filename + "] уже существует!");
        }

        String storageName = UUID.randomUUID() + "___" + filename;
        Path targetPath = storageLocation.resolve(storageName);

        try (InputStream is = file.getInputStream()) {
            Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось сохранить файл на диск", e);
        }

        FileEntity fileEntity = new FileEntity();
        fileEntity.setUser(user);
        fileEntity.setFilename(filename);
        fileEntity.setStorageName(storageName);
        fileEntity.setSize(file.getSize());
        fileEntity.setContentType(file.getContentType());
        fileRepository.save(fileEntity);
    }

    @Transactional(readOnly = true)
    public List<FileResponse> listFiles(String token, int limit) {
        User user = getUserByToken(token);
        return fileRepository.findByUserOrderByCreatedAtDesc(user, Limit.of(limit))
                .stream()
                .map(file -> new FileResponse(file.getFilename(), file.getSize()))
                .toList();
    }

    @Transactional
    public void deleteFile(String token, String filename) {
        User user = getUserByToken(token);
        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, filename)
                .orElseThrow(() -> new BadRequestException("Файл с именем [" + filename + "] не найден!"));
        Path filePath = storageLocation.resolve(fileEntity.getStorageName());
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось удалить файл с диска", e);
        }
        fileRepository.delete(fileEntity);
    }

    @Transactional(readOnly = true)
    public byte[] downloadFile(String token, String filename) {
        User user = getUserByToken(token);
        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, filename)
                .orElseThrow(() -> new BadRequestException("Файл с именем [" + filename + "] не найден!"));
        Path filePath = storageLocation.resolve(fileEntity.getStorageName());
        try {
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось прочитать файл с диска", e);
        }
    }

    @Transactional
    public void renameFile(String token, String oldFilename, String newFilename) {
        User user = getUserByToken(token);
        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, oldFilename)
                .orElseThrow(() -> new BadRequestException("Файл с именем [" + oldFilename + "] не найден!"));
        if (fileRepository.existsByUserAndFilename(user, newFilename)) {
            throw new BadRequestException("Файл с именем [" + newFilename + "] уже существует!");
        }
        fileEntity.setFilename(newFilename);
        fileRepository.save(fileEntity);
    }

}
