package com.naturals.franchise.auth.profile.dto.response;

import java.util.List;

public class CompletenessResponse {

    // 0-100: how many of the 4 compliance sections have all mandatory fields filled
    private int complianceCompleteness;

    // 0-100: % of relation entries that have at least one of DOB / anniversary date
    private int relationshipRichness;

    // what is still missing for compliance completeness
    private List<String> missingComplianceItems;

    public CompletenessResponse(int complianceCompleteness, int relationshipRichness,
                                List<String> missingComplianceItems) {
        this.complianceCompleteness = complianceCompleteness;
        this.relationshipRichness = relationshipRichness;
        this.missingComplianceItems = missingComplianceItems;
    }

    public int getComplianceCompleteness() { return complianceCompleteness; }
    public void setComplianceCompleteness(int complianceCompleteness) {
        this.complianceCompleteness = complianceCompleteness;
    }

    public int getRelationshipRichness() { return relationshipRichness; }
    public void setRelationshipRichness(int relationshipRichness) {
        this.relationshipRichness = relationshipRichness;
    }

    public List<String> getMissingComplianceItems() { return missingComplianceItems; }
    public void setMissingComplianceItems(List<String> missingComplianceItems) {
        this.missingComplianceItems = missingComplianceItems;
    }
}
