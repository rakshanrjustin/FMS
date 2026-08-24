package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.dto.request.CreateSalonRequest;
import com.naturals.franchise.auth.profile.dto.request.TransferFirmRequest;
import com.naturals.franchise.auth.profile.dto.response.SalonResponse;

public interface SalonService {
    SalonResponse createSalon(Long firmId, CreateSalonRequest req, Long callerUserId);
    SalonResponse updateSalon(Long salonId, CreateSalonRequest req, Long callerUserId);
    SalonResponse transferFirm(Long salonId, TransferFirmRequest req, Long callerUserId);
}
