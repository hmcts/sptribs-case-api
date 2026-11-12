package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What came back by the responses due date, and what that means for the case.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsResponsesOutcome implements HasLabel {

    ALL_RECEIVED("All responses received"),

    RESPONDENT_MISSING_PROCEED("Respondent has not responded: proceed without"),

    APPLICANT_MISSING_REFER("Applicant has not complied: refer to a judge"),

    APPLICANT_MISSING_CLOSE("Applicant has not complied: strike out");

    private final String label;
}
