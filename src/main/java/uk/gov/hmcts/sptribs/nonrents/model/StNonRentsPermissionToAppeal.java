package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import java.time.LocalDate;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * A request for permission to appeal to the Upper Tribunal (Lands Chamber).
 *
 * <p>The judge who heard the case first considers whether to review the decision; only if they
 * do not is permission granted or refused.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsPermissionToAppeal {

    @JsonProperty("RequestedDate")
    @CCD(
        label = "Date permission to appeal was requested",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate requestedDate;

    @JsonProperty("RequestedBy")
    @CCD(
        label = "Requested by",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String requestedBy;

    @JsonProperty("DecisionReviewed")
    @CCD(
        label = "Will the decision be reviewed?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo decisionReviewed;

    @JsonProperty("Granted")
    @CCD(
        label = "Is permission to appeal granted?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo granted;

    @JsonProperty("Notes")
    @CCD(
        label = "Notes",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String notes;
}
