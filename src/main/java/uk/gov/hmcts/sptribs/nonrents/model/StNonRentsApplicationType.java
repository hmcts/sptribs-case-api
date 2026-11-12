package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDefaultRoute.ORAL;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDefaultRoute.PAPER;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsSubjectShape.PROPERTY;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsSubjectShape.SITE;

/**
 * The non-rent application types the demo supports, and what each implies for the case.
 *
 * <p>This stands in for a registry keyed by application type — the {@code caseinfo.apps} /
 * {@code AppsConfig} pattern, where each entry is configuration rather than code. It is an
 * enum only for the demo: the Property Chamber has dozens of non-rent application types, and
 * adding one should not need a release. Everything the progression needs to know about a type
 * is here, so the states and events stay the same for all of them.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsApplicationType implements HasLabel {

    LEASEHOLD_3("Leasehold 3", "Leasehold 3 – determination of service charges", PROPERTY, 11_400, 22_700, ORAL),

    PH9("PH9", "PH9 – pitch fee determination (site owner or occupier)", SITE, 2_300, 0, PAPER),

    PH13("PH13", "PH13 – pitch fee determination (local authority site owner)", SITE, 2_300, 0, PAPER);

    private final String formRef;
    private final String label;
    /** Whether the application is about a property or a park home site; drives which sections apply. */
    private final StNonRentsSubjectShape subjectShape;
    private final long applicationFeePence;
    /** Zero where the application type carries no hearing fee. */
    private final long hearingFeePence;
    private final StNonRentsDefaultRoute defaultRoute;
}
