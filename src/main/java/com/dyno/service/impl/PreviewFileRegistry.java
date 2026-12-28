package com.dyno.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.dyno.dto.DecryptedFile;
import com.dyno.entity.User;
import com.dyno.service.FileService;

@Service
public class PreviewFileRegistry {
    private final FileService fileService;

    private final Map<String, DecryptedFile> previews =
            new ConcurrentHashMap<>();

    public PreviewFileRegistry(FileService fileService) {
        this.fileService = fileService;
    }
    public DecryptedFile getOrCreate(UUID fileId, User user)
            throws IOException {

        String key = user.getId() + ":" + fileId;

        try {
            return previews.computeIfAbsent(key, ignored -> {
                try {
                    return fileService.download(fileId, user);
                } catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                }
            });

        } catch (UncheckedIOException ex) {
            throw ex.getCause();
        }
    }

    public void remove(UUID fileId, UUID userId) {
        String key = userId + ":" + fileId;
        previews.remove(key);
    }

}
