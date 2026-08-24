package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.dto.request.CreateFirmRequest;
import com.naturals.franchise.auth.profile.dto.request.TransferOwnershipRequest;
import com.naturals.franchise.auth.profile.dto.response.FirmResponse;

public interface FirmService {
    FirmResponse createFirm(Long franchiseeId, CreateFirmRequest req, Long callerUserId);
    FirmResponse updateFirm(Long firmId, CreateFirmRequest req, Long callerUserId);
    FirmResponse transferOwnership(Long firmId, TransferOwnershipRequest req, Long callerUserId);
}
