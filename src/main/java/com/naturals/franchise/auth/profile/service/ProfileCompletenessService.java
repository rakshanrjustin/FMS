package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.dto.response.CompletenessResponse;

public interface ProfileCompletenessService {
    CompletenessResponse getCompleteness(Long franchiseeId);
}
