package com.dyno.service;

import com.dyno.dto.admin.AdminLoginRequest;
import com.dyno.dto.admin.AdminLoginResponse;
import com.dyno.entity.Admin;

public interface AdminAuthService {

    AdminLoginResponse login(AdminLoginRequest request);
    Admin authenticate(AdminLoginRequest request);
}
