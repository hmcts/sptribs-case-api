package uk.gov.hmcts.sptribs.document.content;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.caseworker.model.EditCicaCaseDetails;
import uk.gov.hmcts.sptribs.caseworker.model.HearingSummary;
import uk.gov.hmcts.sptribs.caseworker.model.Listing;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.HearingFormat;
import uk.gov.hmcts.sptribs.ciccase.model.HearingState;
import uk.gov.hmcts.sptribs.ciccase.model.SchemeCic;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.CICA_REFERENCE_NUMBER;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.DECISION_SIGNATURE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_DATE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_VENUE_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.MAIN_CONTENT;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.MEMBER_LIST;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.SUBJECT_FULL_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.formatter;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.getMembers;

@ExtendWith(MockitoExtension.class)
public class DecisionTemplateContentTest {

    @InjectMocks
    private DecisionTemplateContent templateContent;

    @Test
    public void shouldSuccessfullyApplyDecisionContent() {
        final CaseData caseData = buildCaseData();
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .hearingFormat(HearingFormat.HYBRID)
            .summary(summary)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    public void shouldSuccessfullyApplyHearingVenueForDecisionContentWithFaceToFaceHearingFormat() {
        final CaseData caseData = buildCaseData();
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .hearingFormat(HearingFormat.FACE_TO_FACE)
            .hearingVenueNameAndAddress("East London Tribunal Hearing Centre-2 Clove Crescent, East India Dock London")
            .summary(summary)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(
                entry(
                    HEARING_VENUE_NAME,
                    "East London Tribunal Hearing Centre-2 Clove Crescent, East India Dock London"
                )
            )
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @ParameterizedTest
    @EnumSource(value = HearingFormat.class, names = {"FACE_TO_FACE"}, mode = EnumSource.Mode.EXCLUDE)
    public void shouldSuccessfullyApplyRemoteHearingVenueForDecisionContentWithNonFaceToFaceHearingFormat(
            HearingFormat nonFaceToFaceHearingFormat
    ) {
        final CaseData caseData = buildCaseData();
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .hearingFormat(nonFaceToFaceHearingFormat)
            .hearingVenueNameAndAddress("East London Tribunal Hearing Centre-2 Clove Crescent, East India Dock London")
            .summary(summary)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    public void shouldSuccessfullyApplyDecisionContentWithCicaReferenceNumber() {
        final CaseData caseData = buildCaseData();
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        caseData.setEditCicaCaseDetails(
            EditCicaCaseDetails.builder()
                .cicaReferenceNumber("X/12/123456-TM1A")
                .build()
        );
        final HearingSummary summary = HearingSummary.builder()
                .memberList(getMembers())
                .subjectName("John Smith")
                .build();
        final Listing listing = Listing.builder()
                .date(LocalDate.now())
                .hearingTime("11::00")
                .hearingStatus(HearingState.Complete)
                .hearingFormat(HearingFormat.HYBRID)
                .summary(summary)
                .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, "CICA Ref: X/12/123456-TM1A"))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    public void shouldSuccessfullyApplyDecisionContentNoMembers() {
        final CaseData caseData = buildCaseData();
        final HearingSummary summary = HearingSummary.builder()
            .build();
        final Listing listing = Listing.builder()
            .summary(summary)
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingFormat(HearingFormat.HYBRID)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));
        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, null))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, ""));
    }

    @Test
    void shouldSuccessfullyApplyDecisionContentWithEmptyDate() {
        final CaseData caseData = buildCaseData();
        final HearingSummary summary = HearingSummary.builder()
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .summary(summary)
            .hearingFormat(HearingFormat.HYBRID)
            .date(null)
            .hearingTime("15:30")
            .build();

        //Using a spy as getLatestCompletedHearing cannot handle a null date
        final CaseData caseDataMock = spy(caseData);
        when(caseDataMock.getLatestCompletedHearing()).thenReturn(listing);

        final Map<String, Object> result = templateContent.apply(caseDataMock, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(HEARING_DATE, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(MEMBER_LIST, ""));
    }

    @Test
    void shouldSuccessfullyApplyDecisionContentWithFatalSubcategory() {
        final CaseData caseData = buildCaseDataWithSubcategory(CaseSubcategory.FATAL, true);
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .hearingFormat(HearingFormat.HYBRID)
            .summary(summary)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "Jane Doe"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    void shouldSuccessfullyApplyDecisionContentWithMinorSubcategory() {
        final CaseData caseData = buildCaseDataWithSubcategory(CaseSubcategory.MINOR, true);
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .summary(summary)
            .hearingFormat(HearingFormat.HYBRID)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "Jane Doe"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    void shouldSuccessfullyApplyDecisionContentWithFatalSubcategoryNoApplicant() {
        final CaseData caseData = buildCaseDataWithSubcategory(CaseSubcategory.FATAL, false);
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .summary(summary)
            .hearingFormat(HearingFormat.HYBRID)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    void shouldSuccessfullyApplyDecisionContentWithMinorSubcategoryNoApplicant() {
        final CaseData caseData = buildCaseDataWithSubcategory(CaseSubcategory.MINOR, false);
        caseData.setDecisionSignature("John Doe");
        caseData.setDecisionMainContent("Case Closed");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .summary(summary)
            .hearingFormat(HearingFormat.HYBRID)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "John Doe"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    void shouldSuccessfullyApplyAnonymityOnDecision() {
        CaseData caseData = buildCaseData();
        caseData.getCicCase().setAnonymiseYesOrNo(YesOrNo.YES);
        caseData.getCicCase().setAnonymisedAppellantName("Anonymised Name");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .summary(summary)
            .hearingFormat(HearingFormat.HYBRID)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(SUBJECT_FULL_NAME, "Anonymised Name"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    void shouldNotUseAnonymisedNameOnDecision() {
        CaseData caseData = buildCaseData();
        caseData.getCicCase().setAnonymiseYesOrNo(YesOrNo.NO);
        caseData.getCicCase().setAnonymisedAppellantName("Anonymised Name");
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .summary(summary)
            .hearingFormat(HearingFormat.HYBRID)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    void shouldLeaveNameBlankOnDecisionWhenAnonymisedAppellantNameIsNull() {
        CaseData caseData = buildCaseData();
        caseData.getCicCase().setAnonymiseYesOrNo(YesOrNo.YES);
        final HearingSummary summary = HearingSummary.builder()
            .memberList(getMembers())
            .subjectName("John Smith")
            .build();
        final Listing listing = Listing.builder()
            .date(LocalDate.now())
            .hearingTime("11::00")
            .hearingStatus(HearingState.Complete)
            .summary(summary)
            .hearingFormat(HearingFormat.HYBRID)
            .build();
        final ListValue<Listing> listingListValue = new ListValue<>();
        listingListValue.setValue(listing);
        caseData.setHearingList(List.of(listingListValue));

        Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(HEARING_DATE, LocalDate.now().format(formatter)))
            .contains(entry(SUBJECT_FULL_NAME, ""))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "Remote"))
            .contains(entry(MEMBER_LIST, "Before: Jane Doe"));
    }

    @Test
    void shouldApplyDecisionContentWithoutHearingWhenNoHearingsInCaseData() {
        final CaseData caseData = buildCaseData();
        caseData.getCicCase().setFullName("John Smith");
        caseData.setDecisionSignature("M Farrelly");
        caseData.setDecisionMainContent("Case Closed");
        caseData.setHearingList(List.of());

        final LocalDate decisionDate = LocalDate.of(2026, 5, 15);
        caseData.setCaseIssueDecisionWithoutHearing(
            CaseIssueDecisionWithoutHearing.builder()
                .date(decisionDate)
                .tribunalMember1("Tribunal Judge Farrelly")
                .tribunalMember2("Medical Member Kent")
                .build()
        );

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID, true);

        assertThat(result)
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()))
            .contains(entry(DECISION_SIGNATURE, "M Farrelly"))
            .contains(entry(MAIN_CONTENT, "Case Closed"))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(CICA_REFERENCE_NUMBER, ""))
            .contains(entry(HEARING_VENUE_NAME, "In chambers"))
            .contains(entry(HEARING_DATE, decisionDate.format(formatter)))
            .contains(entry(MEMBER_LIST, "Before: Tribunal Judge Farrelly, Medical Member Kent"));
    }

    private CaseData buildCaseData() {
        final CicCase cicCase = CicCase.builder().schemeCic(SchemeCic.Year1996).build();

        return CaseData.builder()
            .cicCase(cicCase)
            .build();
    }

    private CaseData buildCaseDataWithSubcategory(CaseSubcategory caseSubcategory, boolean applicant) {
        if (applicant) {
            final CicCase cicCase = CicCase.builder()
                .fullName("John Smith")
                .applicantFullName("Jane Doe")
                .caseSubcategory(caseSubcategory)
                .schemeCic(SchemeCic.Year1996).build();

            return CaseData.builder()
                .cicCase(cicCase)
                .build();
        } else {
            final CicCase cicCase = CicCase.builder()
                .fullName("John Smith")
                .caseSubcategory(caseSubcategory)
                .schemeCic(SchemeCic.Year1996).build();

            return CaseData.builder()
                .cicCase(cicCase)
                .build();
        }
    }
}
