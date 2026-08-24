package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.dto.request.CreateFranchiseeRequest;
import com.naturals.franchise.auth.profile.dto.request.FranchiseeRelationRequest;
import com.naturals.franchise.auth.profile.dto.request.UpdateFranchiseeRequest;
import com.naturals.franchise.auth.profile.dto.response.FranchiseeRelationResponse;
import com.naturals.franchise.auth.profile.dto.response.FranchiseeResponse;

public interface FranchiseeService {
    FranchiseeResponse create(CreateFranchiseeRequest req, Long userId);
    FranchiseeResponse getById(Long id);
    FranchiseeResponse update(Long id, UpdateFranchiseeRequest req, Long callerUserId);
    FranchiseeResponse submit(Long id, Long callerUserId);
    FranchiseeRelationResponse addRelation(Long franchiseeId, FranchiseeRelationRequest req, Long callerUserId);
    FranchiseeRelationResponse updateRelation(Long franchiseeId, Long relId, FranchiseeRelationRequest req, Long callerUserId);
    void deleteRelation(Long franchiseeId, Long relId, Long callerUserId);
}
