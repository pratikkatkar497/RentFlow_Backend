
package com.RentFlow.service;

import java.util.List;

import com.RentFlow.dto.request.CreateAdminRequestDTO;
import com.RentFlow.dto.response.AdminUserResponseDTO;

public interface AdminUserService {

    List<AdminUserResponseDTO> getAllUsers();

    List<AdminUserResponseDTO> getAllAdmins();

    AdminUserResponseDTO getUserById(Long id);

    AdminUserResponseDTO updateUserStatus(Long id, boolean enabled);

    AdminUserResponseDTO createAdmin(CreateAdminRequestDTO request);
    
    AdminUserResponseDTO updateAdminStatus(Long id, boolean enabled);
}
