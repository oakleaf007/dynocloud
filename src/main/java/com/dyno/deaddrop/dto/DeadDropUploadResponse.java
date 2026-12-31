package com.dyno.deaddrop.dto;

import java.io.Serializable;
import java.time.Instant;

public class DeadDropUploadResponse implements Serializable {
    String downloadUrl;

    String deletionSecret;

    Instant createdAt;

    Instant expiresAt;

    public DeadDropUploadResponse(String downloadUrl, String deletionSecret, Instant createdAt, Instant expiresAt) {
        super();
        this.downloadUrl = downloadUrl;
        this.deletionSecret = deletionSecret;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }

    public String getDeletionSecret() {
        return deletionSecret;
    }

    public void setDeletionSecret(String deletionSecret) {
        this.deletionSecret = deletionSecret;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

}
