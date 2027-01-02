package com.dyno.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dyno.entity.Storage;
import com.dyno.repository.StorageAccountRepo;
import com.dyno.service.StorageQuotaService;

@ExtendWith(MockitoExtension.class)
public class StorageQuotaServiceImplTest {

    @Mock
    private StorageAccountRepo storageRepo;

    @Mock
    private Storage storage;

    private StorageQuotaService service;

    private UUID userId;

    @BeforeEach
    void setup() {

        service = new StorageQuotaServiceImpl(storageRepo);

        userId = UUID.randomUUID();

        when(storageRepo.findByUserId(userId)).thenReturn(Optional.of(storage));
    }

    @Test
    void reserveQuota_shouldIncreaseReservedBytes() {

        when(storage.getQuotaBytes()).thenReturn(1000L);
        when(storage.getUsedBytes()).thenReturn(200L);
        when(storage.getReserveByte()).thenReturn(100L);

        service.reserveQuota(userId, 300L);

        verify(storage).setReserveByte(400L);
    }

    @Test
    void reserveQuota_shouldThrowWhenQuotaExceeded() {

        when(storage.getQuotaBytes()).thenReturn(1000L);
        when(storage.getUsedBytes()).thenReturn(800L);
        when(storage.getReserveByte()).thenReturn(100L);

        assertThrows(RuntimeException.class, () -> service.reserveQuota(userId, 200L));

        verify(storage, never()).setReserveByte(anyLong());
    }

    @Test
    void finalizeQuota_shouldTransferReservedBytesToUsedBytes() {

        when(storage.getReserveByte()).thenReturn(300L);
        when(storage.getUsedBytes()).thenReturn(200L);

        service.finalizeQuota(userId, 300L);

        verify(storage).setReserveByte(0L);
        verify(storage).setUsedBytes(500L);
    }

    @Test
    void releaseQuota_shouldDecreaseReservedBytes() {

        when(storage.getReserveByte()).thenReturn(500L);

        service.releaseQuota(userId, 200L);

        verify(storage).setReserveByte(300L);
    }

    @Test
    void releaseQuota_shouldRejectMoreThanReserved() {

        when(storage.getReserveByte()).thenReturn(100L);

        assertThrows(IllegalStateException.class, () -> service.releaseQuota(userId, 200L));

        verify(storage, never()).setReserveByte(anyLong());
    }

    @Test
    void releaseUsedQuota_shouldDecreaseUsedBytes() {

        when(storage.getUsedBytes()).thenReturn(500L);

        service.releaseUsedQuota(userId, 200L);

        verify(storage).setUsedBytes(300L);
    }

    @Test
    void releaseUsedQuota_shouldRejectMoreThanUsed() {

        when(storage.getUsedBytes()).thenReturn(100L);

        assertThrows(IllegalStateException.class, () -> service.releaseUsedQuota(userId, 200L));

        verify(storage, never()).setUsedBytes(anyLong());
    }

    @Test
    void reserveQuota_shouldThrowWhenStorageAccountMissing() {

        when(storageRepo.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> service.reserveQuota(userId, 100L));
    }

}
