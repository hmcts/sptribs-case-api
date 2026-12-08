package uk.gov.hmcts.sptribs.tax.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultStateAccess;

import java.util.Arrays;
import java.util.Optional;

/**
 * States for the Tax case type: where a First-tier Tribunal (Tax Chamber) case is waiting.
 *
 * <p>Each state is a queue someone works. The track decides which states a case passes
 * through, not which case type it is.
 *
 * <p>Not {@code ciccase.model.State}: its hints reference CIC case fields. The name is
 * prefixed because {@code generateTypeScript} has a flat namespace and a second
 * {@code State} collides.
 */
@RequiredArgsConstructor
@Getter
public enum StTaxState {

    @CCD(
        label = "Received",
        access = {DefaultStateAccess.class}
    )
    Received("Received"),

    @CCD(
        label = "Returned to the appellant",
        access = {DefaultStateAccess.class}
    )
    Returned("Returned"),

    @CCD(
        label = "Accepted",
        access = {DefaultStateAccess.class}
    )
    Accepted("Accepted"),

    @CCD(
        label = "Awaiting statement of case",
        access = {DefaultStateAccess.class}
    )
    AwaitingStatementOfCase("AwaitingStatementOfCase"),

    @CCD(
        label = "With the registrar",
        access = {DefaultStateAccess.class}
    )
    WithRegistrar("WithRegistrar"),

    @CCD(
        label = "Ready to list",
        access = {DefaultStateAccess.class}
    )
    ReadyToList("ReadyToList"),

    @CCD(
        label = "Listed",
        access = {DefaultStateAccess.class}
    )
    Listed("Listed"),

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
        label = "Set aside or permission to appeal",
        access = {DefaultStateAccess.class}
    )
    PermissionToAppeal("PermissionToAppeal"),

    @CCD(
        label = "Stayed",
        access = {DefaultStateAccess.class}
    )
    Stayed("Stayed"),

    @CCD(
        label = "Closed",
        access = {DefaultStateAccess.class}
    )
    Closed("Closed");

    private final String name;

    public static Optional<StTaxState> fromName(final String name) {
        return Arrays.stream(values()).filter(state -> state.name.equals(name)).findFirst();
    }
}
