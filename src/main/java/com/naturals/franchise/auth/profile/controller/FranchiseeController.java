package com.naturals.franchise.auth.profile.controller;

import com.naturals.franchise.auth.profile.dto.request.CreateFranchiseeRequest;
import com.naturals.franchise.auth.profile.dto.request.FranchiseeRelationRequest;
import com.naturals.franchise.auth.profile.dto.request.SectionRejectRequest;
import com.naturals.franchise.auth.profile.dto.request.UpdateFranchiseeRequest;
import com.naturals.franchise.auth.profile.dto.response.CompletenessResponse;
import com.naturals.franchise.auth.profile.dto.response.FranchiseeRelationResponse;
import com.naturals.franchise.auth.profile.dto.response.FranchiseeResponse;
import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusHistoryResponse;
import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusResponse;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.service.FranchiseeService;
import com.naturals.franchise.auth.profile.service.ProfileCompletenessService;
import com.naturals.franchise.auth.profile.service.ProfileSectionService;
import com.naturals.franchise.auth.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class FranchiseeController {

    private final FranchiseeService franchiseeService;
    private final ProfileCompletenessService completenessService;
    private final ProfileSectionService sectionService;

    public FranchiseeController(FranchiseeService franchiseeService,
                                ProfileCompletenessService completenessService,
                                ProfileSectionService sectionService) {
        this.franchiseeService = franchiseeService;
        this.completenessService = completenessService;
        this.sectionService = sectionService;
    }

    @GetMapping("/franchisees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CORPORATE_ADMIN', 'STATE_HEAD', 'REGIONAL_MANAGER', 'CLUSTER_MANAGER')")
    public ResponseEntity<Page<FranchiseeResponse>> listFranchisees(
            @RequestParam(required = false) SectionStatus sectionStatus,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(franchiseeService.listFranchisees(sectionStatus, pageable));
    }

    @PostMapping("/franchisees")
    public ResponseEntity<FranchiseeResponse> create(
            @Valid @RequestBody CreateFranchiseeRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FranchiseeResponse response = franchiseeService.create(req, userDetails.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/franchisees/{id}")
    public ResponseEntity<FranchiseeResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(franchiseeService.getById(id));
    }

    @PatchMapping("/franchisees/{id}")
    public ResponseEntity<FranchiseeResponse> update(
            @PathVariable Long id,
            @RequestBody UpdateFranchiseeRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(franchiseeService.update(id, req, userDetails.getUserId()));
    }

    @PostMapping("/franchisees/{id}/relations")
    public ResponseEntity<FranchiseeRelationResponse> addRelation(
            @PathVariable Long id,
            @Valid @RequestBody FranchiseeRelationRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        FranchiseeRelationResponse response = franchiseeService.addRelation(id, req, userDetails.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/franchisees/{id}/relations/{relId}")
    public ResponseEntity<FranchiseeRelationResponse> updateRelation(
            @PathVariable Long id,
            @PathVariable Long relId,
            @Valid @RequestBody FranchiseeRelationRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(franchiseeService.updateRelation(id, relId, req, userDetails.getUserId()));
    }

    @DeleteMapping("/franchisees/{id}/relations/{relId}")
    public ResponseEntity<Void> deleteRelation(
            @PathVariable Long id,
            @PathVariable Long relId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        franchiseeService.deleteRelation(id, relId, userDetails.getUserId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/franchisees/{id}/submit")
    public ResponseEntity<FranchiseeResponse> submit(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(franchiseeService.submit(id, userDetails.getUserId()));
    }

    @GetMapping("/franchisees/{id}/completeness")
    public ResponseEntity<CompletenessResponse> getCompleteness(@PathVariable Long id) {
        return ResponseEntity.ok(completenessService.getCompleteness(id));
    }

    @PostMapping("/franchisees/{franchiseeId}/sections/{section}/verify")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CORPORATE_ADMIN', 'STATE_HEAD', 'REGIONAL_MANAGER', 'CLUSTER_MANAGER')")
    public ResponseEntity<ProfileSectionStatusResponse> verifySection(
            @PathVariable Long franchiseeId,
            @PathVariable ProfileSection section,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        ProfileSectionStatusResponse response = sectionService.verifySection(
                franchiseeId, section, userDetails.getUserId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/franchisees/{franchiseeId}/sections/{section}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CORPORATE_ADMIN', 'STATE_HEAD', 'REGIONAL_MANAGER', 'CLUSTER_MANAGER')")
    public ResponseEntity<ProfileSectionStatusResponse> rejectSection(
            @PathVariable Long franchiseeId,
            @PathVariable ProfileSection section,
            @Valid @RequestBody SectionRejectRequest req,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        ProfileSectionStatusResponse response = sectionService.rejectSection(
                franchiseeId, section, req.getRejectionReason(), userDetails.getUserId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/franchisees/{franchiseeId}/sections")
    public ResponseEntity<List<ProfileSectionStatusResponse>> getSections(@PathVariable Long franchiseeId) {
        return ResponseEntity.ok(sectionService.getSectionStatuses(franchiseeId));
    }

    @GetMapping("/franchisees/{franchiseeId}/sections/{section}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CORPORATE_ADMIN', 'STATE_HEAD', 'REGIONAL_MANAGER', 'CLUSTER_MANAGER')")
    public ResponseEntity<List<ProfileSectionStatusHistoryResponse>> getSectionHistory(
            @PathVariable Long franchiseeId,
            @PathVariable ProfileSection section) {
        return ResponseEntity.ok(sectionService.getSectionHistory(franchiseeId, section));
    }
}
