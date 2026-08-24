package com.naturals.franchise.auth.profile.controller;

import com.naturals.franchise.auth.profile.dto.request.CreateFirmRequest;
import com.naturals.franchise.auth.profile.dto.request.TransferOwnershipRequest;
import com.naturals.franchise.auth.profile.dto.response.FirmResponse;
import com.naturals.franchise.auth.profile.service.FirmService;
import com.naturals.franchise.auth.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class FirmController {

    private final FirmService firmService;

    public FirmController(FirmService firmService) {
        this.firmService = firmService;
    }

    @PostMapping("/franchisees/{franchiseeId}/firms")
    public ResponseEntity<FirmResponse> createFirm(
            @PathVariable Long franchiseeId,
            @Valid @RequestBody CreateFirmRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FirmResponse response = firmService.createFirm(franchiseeId, req, userDetails.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/firms/{firmId}")
    public ResponseEntity<FirmResponse> updateFirm(
            @PathVariable Long firmId,
            @RequestBody CreateFirmRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(firmService.updateFirm(firmId, req, userDetails.getUserId()));
    }

    @PostMapping("/firms/{firmId}/transfer-ownership")
    public ResponseEntity<FirmResponse> transferOwnership(
            @PathVariable Long firmId,
            @Valid @RequestBody TransferOwnershipRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(firmService.transferOwnership(firmId, req, userDetails.getUserId()));
    }
}
