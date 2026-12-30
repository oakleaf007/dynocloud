package com.dyno.service;

import java.util.UUID;

import com.dyno.dto.StorageInfo;

public interface StorageQuotaService {
    StorageInfo checkQuota(UUID id);

    void reserveQuota(UUID userId, long fileSize);

    void finalizeQuota(UUID userId, long fileSize);

    void releaseQuota(UUID userId, long fileSize);

    void releaseUsedQuota(UUID userId, long fileSize);

    void reset(UUID userId);

}
