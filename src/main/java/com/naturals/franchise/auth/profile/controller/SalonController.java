package com.naturals.franchise.auth.profile.controller;

import com.naturals.franchise.auth.profile.dto.request.CreateSalonRequest;
import com.naturals.franchise.auth.profile.dto.request.TransferFirmRequest;
import com.naturals.franchise.auth.profile.dto.response.SalonResponse;
import com.naturals.franchise.auth.profile.service.SalonService;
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
public class SalonController {

    private final SalonService salonService;

    public SalonController(SalonService salonService) {
        this.salonService = salonService;
    }

    @PostMapping("/firms/{firmId}/salons")
    public ResponseEntity<SalonResponse> createSalon(
            @PathVariable Long firmId,
            @Valid @RequestBody CreateSalonRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        SalonResponse response = salonService.createSalon(firmId, req, userDetails.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/salons/{salonId}")
    public ResponseEntity<SalonResponse> updateSalon(
            @PathVariable Long salonId,
            @RequestBody CreateSalonRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(salonService.updateSalon(salonId, req, userDetails.getUserId()));
    }

    @PostMapping("/salons/{salonId}/transfer-firm")
    public ResponseEntity<SalonResponse> transferFirm(
            @PathVariable Long salonId,
            @Valid @RequestBody TransferFirmRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(salonService.transferFirm(salonId, req, userDetails.getUserId()));
    }
}
