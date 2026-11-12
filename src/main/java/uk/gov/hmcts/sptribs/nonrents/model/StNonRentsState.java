package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultStateAccess;

/**
 * States for the Non-Rents case type — the Level 1 progression every Property Chamber
 * (Residential Property) non-rent application follows, whatever its application type.
 *
 * <p>Fees, vetting, directions, responses, hearing and decision are each a state because
 * each is a queue someone works: the application type changes the questions asked and the
 * fees charged, not the progression.
 *
 * <p>Not {@code ciccase.model.State}: its hints reference CIC case fields. The name is
 * prefixed because {@code generateTypeScript} has a flat namespace and a second
 * {@code State} collides.
 */
@RequiredArgsConstructor
@Getter
public enum StNonRentsState {

    @CCD(
        label = "Application received",
        access = {DefaultStateAccess.class}
    )
    Submitted("Submitted"),

    @CCD(
        label = "Awaiting application fee",
        access = {DefaultStateAccess.class}
    )
    AwaitingFee("AwaitingFee"),

    @CCD(
        label = "Vetting",
        access = {DefaultStateAccess.class}
    )
    Vetting("Vetting"),

    @CCD(
        label = "Awaiting further information",
        access = {DefaultStateAccess.class}
    )
    AwaitingInformation("AwaitingInformation"),

    @CCD(
        label = "Awaiting directions",
        access = {DefaultStateAccess.class}
    )
    AwaitingDirections("AwaitingDirections"),

    @CCD(
        label = "Awaiting responses",
        access = {DefaultStateAccess.class}
    )
    AwaitingResponses("AwaitingResponses"),

    @CCD(
        label = "Case preparation",
        access = {DefaultStateAccess.class}
    )
    CasePreparation("CasePreparation"),

    @CCD(
        label = "Awaiting hearing fee",
        access = {DefaultStateAccess.class}
    )
    AwaitingHearingFee("AwaitingHearingFee"),

    @CCD(
        label = "Ready for hearing",
        access = {DefaultStateAccess.class}
    )
    ReadyForHearing("ReadyForHearing"),

    @CCD(
        label = "Awaiting decision",
        access = {DefaultStateAccess.class}
    )
    AwaitingDecision("AwaitingDecision"),

    @CCD(
        label = "Decided",
        access = {DefaultStateAccess.class}
    )
    Decided("Decided"),

    @CCD(
        label = "Permission to appeal requested",
        access = {DefaultStateAccess.class}
    )
    PermissionToAppeal("PermissionToAppeal"),

    @CCD(
        label = "Closed",
        access = {DefaultStateAccess.class}
    )
    Closed("Closed");

    private final String name;
}
