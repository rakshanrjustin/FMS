package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.entity.FranchiseeRelation;
import com.naturals.franchise.auth.profile.entity.ImportantDate;
import com.naturals.franchise.auth.profile.enums.Recurrence;
import com.naturals.franchise.auth.profile.repository.ImportantDateRepository;
import com.naturals.franchise.auth.profile.service.ImportantDateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ImportantDateServiceImpl implements ImportantDateService {

    private final ImportantDateRepository importantDateRepository;

    public ImportantDateServiceImpl(ImportantDateRepository importantDateRepository) {
        this.importantDateRepository = importantDateRepository;
    }

    @Override
    public void syncRelationDates(FranchiseeRelation relation) {
        importantDateRepository.deleteByEntityTypeAndEntityId("RELATION", relation.getId());

        if (relation.getDateOfBirth() != null) {
            ImportantDate bd = new ImportantDate();
            bd.setEntityType("RELATION");
            bd.setEntityId(relation.getId());
            bd.setDateType("BIRTHDAY");
            bd.setDateValue(relation.getDateOfBirth());
            bd.setRecurrence(Recurrence.YEARLY);
            importantDateRepository.save(bd);
        }

        if (relation.getAnniversaryDate() != null) {
            ImportantDate ann = new ImportantDate();
            ann.setEntityType("RELATION");
            ann.setEntityId(relation.getId());
            ann.setDateType("ANNIVERSARY");
            ann.setDateValue(relation.getAnniversaryDate());
            ann.setRecurrence(Recurrence.YEARLY);
            importantDateRepository.save(ann);
        }
    }

    @Override
    public void deleteRelationDates(Long relationId) {
        importantDateRepository.deleteByEntityTypeAndEntityId("RELATION", relationId);
    }
}
