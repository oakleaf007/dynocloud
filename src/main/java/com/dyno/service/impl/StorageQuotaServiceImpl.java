package com.dyno.service.impl;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.dyno.dto.StorageInfo;
import com.dyno.entity.Storage;
import com.dyno.repository.StorageAccountRepo;
import com.dyno.service.StorageQuotaService;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class StorageQuotaServiceImpl implements StorageQuotaService {

    private final StorageAccountRepo storageRepo;

    public StorageQuotaServiceImpl(StorageAccountRepo storageRepo) {
        super();
        this.storageRepo = storageRepo;
    }

    @Override
    public StorageInfo checkQuota(UUID id) {
        // TODO Auto-generated method stub
        Storage storage = storageRepo.findByUserId(id).orElseThrow(() -> new RuntimeException("Storage not found"));

        long availableBytes = storage.getQuotaBytes() - storage.getUsedBytes() - storage.getReserveByte();

        long totalBytes = storage.getQuotaBytes();

        float totalStorage = totalBytes / (1024.0f * 1024 * 1024);
        float availableStorage = availableBytes / (1024.0f * 1024 * 1024);

        return new StorageInfo(totalStorage, availableStorage);
    }

    @Override
    public void reserveQuota(UUID userId, long fileSize) {
        // TODO Auto-generated method stub
        Storage storage = storageRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Storage account not found"));
        long availableBytes = storage.getQuotaBytes() - storage.getUsedBytes() - storage.getReserveByte();
        if (fileSize > availableBytes) {
            throw new RuntimeException("Storage quota exceeded");
        }
        storage.setReserveByte(storage.getReserveByte() + fileSize);
    }

    @Override
    @Transactional
    public void finalizeQuota(UUID userId, long fileSize) {
        // TODO Auto-generated method stub
        Storage storage = storageRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Storage account not found"));

        storage.setReserveByte(storage.getReserveByte() - fileSize);

        storage.setUsedBytes(storage.getUsedBytes() + fileSize);

    }

    @Override
    @Transactional
    public void releaseQuota(UUID userId, long fileSize) {
        Storage storage = storageRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Storage account not found"));
        long reserved = storage.getReserveByte();
        System.out.println(reserved);

        if (fileSize <= 0) {
            throw new IllegalArgumentException("Invalid file size");
        }

        if (reserved < fileSize) {
            throw new IllegalStateException(
                    "Cannot release more quota than reserved. Reserved: " + reserved + ", requested: " + fileSize);
        }
        storage.setReserveByte(reserved - fileSize);

    }

    @Override
    @Transactional
    public void releaseUsedQuota(UUID userId, long fileSize) {
        // TODO Auto-generated method stub
        Storage storage = storageRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Storage account not found"));

        long usedBytes = storage.getUsedBytes();
        if (fileSize <= 0) {
            throw new IllegalArgumentException("File size must be positive");
        }
        if (fileSize > usedBytes) {
            throw new IllegalStateException("Cannot release more quota than currently used");
        }
        storage.setUsedBytes(storage.getUsedBytes() - fileSize);
    }

    @Override
    public void reset(UUID userId) {
        // TODO Auto-generated method stub
        Storage storage = storageRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Storage account not found"));
        storage.setReserveByte(0);

    }

}
