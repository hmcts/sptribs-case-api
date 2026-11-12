package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * A party's role in the application. The human-readable role, which varies by application type, is held alongside it.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsPartyRole implements HasLabel {

    APPLICANT("Applicant"),

    RESPONDENT("Respondent"),

    LANDLORD("Landlord"),

    OTHER("Other interested person");

    private final String label;
}
