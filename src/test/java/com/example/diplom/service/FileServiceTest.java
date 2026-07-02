package com.example.diplom.service;

import com.example.diplom.config.StorageProperties;
import com.example.diplom.dto.FileResponse;
import com.example.diplom.entity.FileEntity;
import com.example.diplom.entity.Token;
import com.example.diplom.entity.User;
import com.example.diplom.exception.BadRequestException;
import com.example.diplom.repository.FileRepository;
import com.example.diplom.repository.TokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты сервиса для работы с файлами")
class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private TokenRepository tokenRepository;

    private StorageProperties storageProperties;
    private FileService fileService;

    @TempDir
    Path temp;

    private User testUser;
    private Token testToken;

    private static final String TOKEN_VALUE = "test-token-uuid";

    @BeforeEach
    void setUp() {
        storageProperties = new StorageProperties(temp.toString());
        fileService = new FileService(fileRepository, tokenRepository, storageProperties);
        fileService.init();

        // Создаем пользователя
        testUser = new User();
        testUser.setId(1L);

        // Создаем токен
        testToken = new Token();
        testToken.setToken(TOKEN_VALUE);
        testToken.setUser(testUser);
    }

    @Test
    @DisplayName("При загрузке файла идет сохранение его на диск и в базу данных")
    void whenFileUploadsThanFileShouldBeSavedInDiskAndDatabase() {

        MultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "test content".getBytes()
        );

        when(tokenRepository.findByToken(TOKEN_VALUE))
                .thenReturn(Optional.of(testToken));

        when(fileRepository.existsByUserAndFilename(testUser, "test.txt"))
                .thenReturn(false);

        when(fileRepository.save(any(FileEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        fileService.uploadFiles(TOKEN_VALUE, "test.txt", file);

        verify(fileRepository).save(argThat(entity ->
                entity.getFilename().equals("test.txt")
                        && entity.getSize() == file.getSize()
                        && entity.getUser().equals(testUser)
        ));
    }

    @Test
    @DisplayName("Если файл уже существует, выбрасывается BadRequestException")
    void whenDuplicateFileShouldBeUploadsThanThrowsBadRequestExc() {

        MultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "content".getBytes()
        );

        when(tokenRepository.findByToken(TOKEN_VALUE))
                .thenReturn(Optional.of(testToken));

        when(fileRepository.existsByUserAndFilename(testUser, "test.txt"))
                .thenReturn(true);

        assertThatThrownBy(() ->
                fileService.uploadFiles(TOKEN_VALUE, "test.txt", file))
                .isInstanceOf(BadRequestException.class);

        verify(fileRepository, never()).save(any());
    }

    @Test
    @DisplayName("При вызове списка файлов возвращаются файлы пользователя")
    void whenUserCallListFilesThanReturnsAllUserFiles() {

        FileEntity entity = new FileEntity(
                1L,
                testUser,
                "test.txt",
                "uuid_test.txt",
                100L,
                "text/plain",
                null
        );

        when(tokenRepository.findByToken(TOKEN_VALUE))
                .thenReturn(Optional.of(testToken));

        when(fileRepository.findByUserOrderByCreatedAtDesc(eq(testUser), any(Limit.class)))
                .thenReturn(List.of(entity));

        List<FileResponse> result = fileService.listFiles(TOKEN_VALUE, 10);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).filename()).isEqualTo("test.txt");
        assertThat(result.get(0).size()).isEqualTo(100L);
    }

    @Test
    @DisplayName("При переименовании файла имя изменяется")
    void whenFileHasBeRenamedThanFilenameShouldBeUpdates() {

        FileEntity entity = new FileEntity(
                1L,
                testUser,
                "old.txt",
                "uuid_old.txt",
                100L,
                "text/plain",
                null
        );

        when(tokenRepository.findByToken(TOKEN_VALUE))
                .thenReturn(Optional.of(testToken));

        when(fileRepository.findByUserAndFilename(testUser, "old.txt"))
                .thenReturn(Optional.of(entity));

        when(fileRepository.existsByUserAndFilename(testUser, "new.txt"))
                .thenReturn(false);

        fileService.renameFile(TOKEN_VALUE, "old.txt", "new.txt");

        assertThat(entity.getFilename()).isEqualTo("new.txt");
    }
}