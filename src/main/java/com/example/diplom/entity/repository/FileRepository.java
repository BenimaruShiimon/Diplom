package com.example.diplom.entity.repository;

import com.example.diplom.entity.FileEntity;
import com.example.diplom.entity.User;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileRepository extends JpaRepository<Long, FileEntity> {
    List<FileEntity> findByUserOrderByCreateAtDesc(User user, Limit limit);

    Optional<FileEntity> findByUserAndFilename(User user, String filename);

    boolean existsByUserAndFilename(User user, String filename);
}
