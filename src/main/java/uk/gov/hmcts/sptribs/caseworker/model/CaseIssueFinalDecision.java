package uk.gov.hmcts.sptribs.caseworker.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionResultWithoutHearing;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;

import java.time.LocalDate;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedList;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
@JsonNaming(PropertyNamingStrategies.UpperCamelCaseStrategy.class)
public class CaseIssueFinalDecision {
    @CCD(
        label = "How would you like to create the decision notice?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private NoticeOption finalDecisionNotice;

    @CCD(
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        typeOverride = FixedList,
        typeParameterOverride = "DecisionTemplate"
    )
    private DecisionTemplate decisionTemplate;

    @CCD(
        label = "Final Decision Document",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        categoryID = "TD"
    )
    private Document finalDecisionDraft;

    @CCD(
        label = "Final decision notice preview",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        categoryID = "TD"
    )
    private Document finalDecisionGuidance;

    @CCD(
        label = "Final Decision Document",
        typeParameterOverride = "OrderDecisionUploadCICDocument",
        access = {DefaultAccess.class}
    )
    private OrderDecisionUploadCICDocument document;

    @CCD(
        label = "Final Decision Date",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate finalDecisionDate;

    /**
     * This field only records results for final decisions made without a hearing.
     * For final decisions made with a hearing, see {@link HearingSummary#outcome}.
     * For reasons a case was closed via the close case event instead of a final decision, see {@link CloseCase#closeCaseReason}.
     */
    @CCD(
        label = "Was the decision allowed or refused?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        typeOverride = FixedRadioList,
        typeParameterOverride = "DecisionResultWithoutHearing"
    )
    private DecisionResultWithoutHearing decisionOutcome;
}
