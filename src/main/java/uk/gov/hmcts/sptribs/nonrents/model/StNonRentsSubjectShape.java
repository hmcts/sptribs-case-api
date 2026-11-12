package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What an application is about: a leasehold property, or a park home site and pitch.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsSubjectShape implements HasLabel {

    PROPERTY("Property"),

    SITE("Park home site and pitch");

    private final String label;
}
