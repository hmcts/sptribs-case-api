package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Why a case was closed.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsCloseReason implements HasLabel {

    DEEMED_WITHDRAWN_APPLICATION_FEE("Deemed withdrawn: application fee not paid"),

    DEEMED_WITHDRAWN_HEARING_FEE("Deemed withdrawn: hearing fee not paid"),

    WITHDRAWN_BY_APPLICANT("Withdrawn by the applicant"),

    OUT_OF_JURISDICTION("Outside the tribunal's jurisdiction"),

    STRUCK_OUT("Struck out"),

    SETTLED_BY_MEDIATION("Settled by mediation"),

    DETERMINED("Determined"),

    PERMISSION_TO_APPEAL_REFUSED("Permission to appeal refused"),

    TRANSFERRED_TO_UPPER_TRIBUNAL("Permission to appeal granted: sent to the Upper Tribunal"),

    OTHER("Other");

    private final String label;
}
