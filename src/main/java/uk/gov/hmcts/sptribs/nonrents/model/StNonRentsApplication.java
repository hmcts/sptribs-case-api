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

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;

/**
 * The application itself: what type it is and how it reached the tribunal.
 *
 * <p>{@code SubjectShape} is derived from the application type when the case is created and is
 * never asked; the property, site and pitch-fee sections key their show conditions off it.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsApplication {

    @JsonProperty("ApplicationType")
    @CCD(
        label = "Application type",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsApplicationType applicationType;

    @JsonProperty("SubjectShape")
    @CCD(
        label = "What the application is about",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsSubjectShape subjectShape;

    @JsonProperty("Channel")
    @CCD(
        label = "How the application was received",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsChannel",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsChannel channel;

    @JsonProperty("ReceivedDate")
    @CCD(
        label = "Date received",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate receivedDate;

    @JsonProperty("CountyCourtClaimNumber")
    @CCD(
        label = "County court claim number",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String countyCourtClaimNumber;

    @JsonProperty("DuplicateCheckDone")
    @CCD(
        label = "Has a duplicate application check been done?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo duplicateCheckDone;
}
