package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.entity.FranchiseeRelation;

public interface ImportantDateService {
    void syncRelationDates(FranchiseeRelation relation);
    void deleteRelationDates(Long relationId);
}
