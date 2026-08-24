package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.dto.request.TransferFirmRequest;
import com.naturals.franchise.auth.profile.dto.request.TransferOwnershipRequest;
import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.FranchiseeOwnershipHistory;
import com.naturals.franchise.auth.profile.entity.Salon;
import com.naturals.franchise.auth.profile.entity.SalonFirmHistory;
import com.naturals.franchise.auth.profile.enums.FirmType;
import com.naturals.franchise.auth.profile.enums.FranchiseeStatus;
import com.naturals.franchise.auth.profile.enums.FranchiseeType;
import com.naturals.franchise.auth.profile.repository.FirmRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeOwnershipHistoryRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.repository.SalonFirmHistoryRepository;
import com.naturals.franchise.auth.profile.repository.SalonRepository;
import com.naturals.franchise.auth.profile.service.impl.FirmServiceImpl;
import com.naturals.franchise.auth.profile.service.impl.SalonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferHistoryTest {

    @Mock SalonRepository salonRepo;
    @Mock FirmRepository firmRepo;
    @Mock FranchiseeRepository franchiseeRepo;
    @Mock SalonFirmHistoryRepository salonFirmHistoryRepo;
    @Mock FranchiseeOwnershipHistoryRepository ownershipHistoryRepo;
    @Mock ProfileSectionStatusRepository sectionRepo;

    private SalonServiceImpl salonService;
    private FirmServiceImpl firmService;

    @BeforeEach
    void setUp() {
        salonService = new SalonServiceImpl(salonRepo, firmRepo, franchiseeRepo, salonFirmHistoryRepo, sectionRepo);
        firmService = new FirmServiceImpl(firmRepo, franchiseeRepo, ownershipHistoryRepo, salonRepo, sectionRepo);
    }

    // ── Salon firm transfer ───────────────────────────────────────────────────

    @Test
    @DisplayName("transferFirm closes current SalonFirmHistory and opens a new one")
    void transferFirm_closesCurrentAndOpensNew() {
        LocalDate transferDate = LocalDate.of(2025, 1, 15);

        Salon salon = salon(10L);
        Firm currentFirm = firm(1L, 100L);
        Firm newFirm = firm(2L, 100L);
        Franchisee owner = franchisee(100L, 99L);

        SalonFirmHistory currentHistory = new SalonFirmHistory();
        currentHistory.setId(5L);
        currentHistory.setSalonId(10L);
        currentHistory.setFirmId(1L);
        currentHistory.setStartDate(LocalDate.of(2022, 1, 1));

        when(salonRepo.findById(10L)).thenReturn(Optional.of(salon));
        when(salonFirmHistoryRepo.findBySalonIdAndEndDateIsNull(10L)).thenReturn(Optional.of(currentHistory));
        when(firmRepo.findById(1L)).thenReturn(Optional.of(currentFirm));
        when(firmRepo.findById(2L)).thenReturn(Optional.of(newFirm));
        when(franchiseeRepo.findById(100L)).thenReturn(Optional.of(owner));
        when(salonFirmHistoryRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TransferFirmRequest req = new TransferFirmRequest();
        req.setNewFirmId(2L);
        req.setTransferDate(transferDate);
        req.setReason("Restructuring");

        salonService.transferFirm(10L, req, 99L);

        ArgumentCaptor<SalonFirmHistory> captor = ArgumentCaptor.forClass(SalonFirmHistory.class);
        verify(salonFirmHistoryRepo, times(2)).save(captor.capture());

        List<SalonFirmHistory> saved = captor.getAllValues();

        // First save: closing the current history
        SalonFirmHistory closed = saved.get(0);
        assertThat(closed.getId()).isEqualTo(5L);
        assertThat(closed.getEndDate()).isEqualTo(transferDate.minusDays(1));

        // Second save: new history record
        SalonFirmHistory opened = saved.get(1);
        assertThat(opened.getFirmId()).isEqualTo(2L);
        assertThat(opened.getSalonId()).isEqualTo(10L);
        assertThat(opened.getStartDate()).isEqualTo(transferDate);
        assertThat(opened.getEndDate()).isNull();
        assertThat(opened.getReason()).isEqualTo("Restructuring");
    }

    // ── Firm ownership transfer ───────────────────────────────────────────────

    @Test
    @DisplayName("transferOwnership logs FranchiseeOwnershipHistory before updating firm")
    void transferOwnership_logsHistoryAndUpdatesFirm() {
        LocalDate transferDate = LocalDate.of(2025, 3, 1);

        Firm firm = firm(20L, 100L);
        Franchisee oldOwner = franchisee(100L, 77L);
        Franchisee newOwner = franchisee(200L, 88L);

        when(firmRepo.findById(20L)).thenReturn(Optional.of(firm));
        when(franchiseeRepo.findById(100L)).thenReturn(Optional.of(oldOwner));
        when(franchiseeRepo.existsById(200L)).thenReturn(true);
        when(ownershipHistoryRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(firmRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(salonRepo.findCurrentSalonsByFirmId(20L)).thenReturn(List.of());

        TransferOwnershipRequest req = new TransferOwnershipRequest();
        req.setNewFranchiseeId(200L);
        req.setTransferDate(transferDate);
        req.setReason("Sale of business");
        req.setApprovedBy(1L);
        req.setSupportingDocumentRef("doc/sale-deed.pdf");

        firmService.transferOwnership(20L, req, 77L);

        ArgumentCaptor<FranchiseeOwnershipHistory> historyCaptor =
                ArgumentCaptor.forClass(FranchiseeOwnershipHistory.class);
        verify(ownershipHistoryRepo).save(historyCaptor.capture());
        FranchiseeOwnershipHistory history = historyCaptor.getValue();
        assertThat(history.getFirmId()).isEqualTo(20L);
        assertThat(history.getOldFranchiseeId()).isEqualTo(100L);
        assertThat(history.getNewFranchiseeId()).isEqualTo(200L);
        assertThat(history.getTransferDate()).isEqualTo(transferDate);
        assertThat(history.getReason()).isEqualTo("Sale of business");
        assertThat(history.getSupportingDocumentRef()).isEqualTo("doc/sale-deed.pdf");

        ArgumentCaptor<Firm> firmCaptor = ArgumentCaptor.forClass(Firm.class);
        verify(firmRepo).save(firmCaptor.capture());
        assertThat(firmCaptor.getValue().getFranchiseeId()).isEqualTo(200L);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Salon salon(Long id) {
        Salon s = new Salon();
        s.setId(id);
        s.setName("Test Salon");
        return s;
    }

    private Firm firm(Long id, Long franchiseeId) {
        Firm f = new Firm();
        f.setId(id);
        f.setName("Test Firm " + id);
        f.setFirmType(FirmType.PROPRIETORSHIP);
        f.setFranchiseeId(franchiseeId);
        return f;
    }

    private Franchisee franchisee(Long id, Long userId) {
        Franchisee f = new Franchisee();
        f.setId(id);
        f.setUserId(userId);
        f.setFranchiseeType(FranchiseeType.INDIVIDUAL);
        f.setOverallStatus(FranchiseeStatus.INCOMPLETE);
        return f;
    }
}
