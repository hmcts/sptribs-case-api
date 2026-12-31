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
import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
@JsonNaming(PropertyNamingStrategies.UpperCamelCaseStrategy.class)
public class CaseIssueDecisionWithoutHearing {
    @CCD(
        label = "How would you like to create the decision notice?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private NoticeOption noticeOption;

    @CCD(
        label = "Templates",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        typeOverride = FixedList,
        typeParameterOverride = "DecisionTemplate"
    )
    private DecisionTemplate template;

    @CCD(
        label = "Main content",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        typeOverride = TextArea
    )
    private String mainContent;

    @CCD(
        label = "Signature",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        typeOverride = TextArea
    )
    private String footer;

    @CCD(
        label = "Decision Document",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        categoryID = "TD"
    )
    private Document draft;

    @CCD(
        label = "Decision Document",
        typeParameterOverride = "OrderDecisionUploadCICDocument",
        access = {DefaultAccess.class}
    )
    private OrderDecisionUploadCICDocument documentUpload;

    @CCD(
        label = "Decision Date",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    @CCD(
        label = "Was the decision allowed or refused?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class},
        typeOverride = FixedRadioList,
        typeParameterOverride = "DecisionResultWithoutHearing"
    )
    private DecisionResultWithoutHearing outcome;

    @CCD(
        label = "Name of Tribunal Member 1",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String tribunalMember1;

    @CCD(
        label = "Name of Tribunal Member 2",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String tribunalMember2;
}
