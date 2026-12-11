
package com.dyno.service;

import com.dyno.dto.admin.StorageOverviewDTO;
import com.dyno.dto.admin.UserInfoDTO;

public interface AdminServices {

    StorageOverviewDTO getGlobalStorageOverview();
    
    UserInfoDTO getAllUsers();

}
