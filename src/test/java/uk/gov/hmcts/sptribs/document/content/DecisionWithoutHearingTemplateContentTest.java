package uk.gov.hmcts.sptribs.document.content;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.SchemeCic;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.DECISION_SIGNATURE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_DATE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_TIME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_VENUE_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.MAIN_CONTENT;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.SUBJECT_FULL_NAME;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;

class DecisionWithoutHearingTemplateContentTest {

    private static final LocalDate ISSUE_DATE = LocalDate.of(2026, 5, 15);

    private DecisionWithoutHearingTemplateContent templateContent;

    @BeforeEach
    void setUp() {
        final Clock fixedClock = Clock.fixed(
            ISSUE_DATE.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault()
        );
        templateContent = new DecisionWithoutHearingTemplateContent(fixedClock);
    }

    @Test
    void shouldUseIssueDateAsHearingDateAndInChambersAsVenue() {
        final CaseData caseData = buildCaseData(CicCase.builder().fullName("John Smith"));

        final Map<String, Object> result = templateContent.apply(caseData, TEST_CASE_ID);

        assertThat(result)
            .contains(entry(HEARING_DATE, "15 May 2026"))
            .contains(entry(HEARING_VENUE_NAME, "In chambers"))
            .contains(entry(HEARING_TIME, ""))
            .contains(entry(SUBJECT_FULL_NAME, "John Smith"))
            .contains(entry(DECISION_SIGNATURE, "Tribunal Judge Farrelly"))
            .contains(entry(MAIN_CONTENT, "main content"))
            .contains(entry("cicCaseSchemeCic", SchemeCic.Year1996.getLabel()));
    }

    @Test
    void shouldNotRequireACompletedHearing() {
        final CaseData caseData = buildCaseData(CicCase.builder().fullName("John Smith"));

        assertThat(caseData.getHearingList()).isNullOrEmpty();
        assertThat(templateContent.apply(caseData, TEST_CASE_ID)).containsKey(HEARING_DATE);
    }

    @Test
    void shouldUseAnonymisedNameWhenAnonymityApplied() {
        final CaseData caseData = buildCaseData(CicCase.builder()
            .fullName("John Smith")
            .anonymiseYesOrNo(YesOrNo.YES)
            .anonymisedAppellantName("Anonymised Name"));

        assertThat(templateContent.apply(caseData, TEST_CASE_ID))
            .contains(entry(SUBJECT_FULL_NAME, "Anonymised Name"));
    }

    @Test
    void shouldUseApplicantNameForFatalSubcategory() {
        final CaseData caseData = buildCaseData(CicCase.builder()
            .fullName("John Smith")
            .applicantFullName("Jane Doe")
            .caseSubcategory(CaseSubcategory.FATAL));

        assertThat(templateContent.apply(caseData, TEST_CASE_ID))
            .contains(entry(SUBJECT_FULL_NAME, "Jane Doe"));
    }

    private CaseData buildCaseData(CicCase.CicCaseBuilder cicCaseBuilder) {
        final CaseData caseData = CaseData.builder()
            .cicCase(cicCaseBuilder.schemeCic(SchemeCic.Year1996).build())
            .build();
        caseData.setDecisionSignature("Tribunal Judge Farrelly");
        caseData.setDecisionMainContent("main content");
        return caseData;
    }
}
