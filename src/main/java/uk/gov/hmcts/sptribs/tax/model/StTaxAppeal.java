package uk.gov.hmcts.sptribs.tax.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.MoneyGBP;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * The appeal or application itself.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxAppeal {

    @JsonProperty("CaseKind")
    @CCD(
        label = "Is this an appeal or an application?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxCaseKind",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxCaseKind caseKind;

    @JsonProperty("ApplicationType")
    @CCD(
        label = "Application type",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxApplicationType applicationType;

    @JsonProperty("Respondent")
    @CCD(
        label = "Respondent",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxRespondent respondent;

    @JsonProperty("TaxType")
    @CCD(
        label = "Type of tax",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxTaxType",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxTaxType taxType;

    @JsonProperty("AppealSubject")
    @CCD(
        label = "What is the appeal about?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxAppealSubject appealSubject;

    @JsonProperty("AmountInDispute")
    @CCD(
        label = "Amount in dispute",
        typeOverride = MoneyGBP,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String amountInDispute;

    @JsonProperty("Grounds")
    @CCD(
        label = "Grounds of appeal or application",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String grounds;

    @JsonProperty("RelatedAppealReference")
    @CCD(
        label = "Reference of the related appeal",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String relatedAppealReference;
}
