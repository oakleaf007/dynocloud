package com.dyno.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import com.dyno.dto.StorageInfo;
import com.dyno.entity.User;

@Controller
public class StorageCheck {

    private UserService userService;
    private StorageQuotaService quotaService;

    static long availableBytes;

    @Value("${dynocloud.max-file-size}")
    static long MAX_FILE_SIZE;

    @Value("${dynocloud.max-request-size}")
    static long MAX_REQUEST_SIZE;

    public StorageCheck(UserService userService, StorageQuotaService quotaService) {
        super();
        this.userService = userService;
        this.quotaService = quotaService;
    }

    public StorageInfo checkAvailableStorage(Authentication auth) {

        User user = userService.getUserByUsername(auth.getName());

        StorageInfo info = quotaService.checkQuota(user.getId());

        return new StorageInfo(

                info.totalStorage(), info.availableStorage());

    }

}
