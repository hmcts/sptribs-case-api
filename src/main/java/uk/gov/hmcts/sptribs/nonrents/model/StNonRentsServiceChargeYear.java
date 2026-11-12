package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * One service charge year in dispute on a Leasehold 3 application.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsServiceChargeYear {

    @JsonProperty("Year")
    @CCD(
        label = "Service charge year",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String year;

    @JsonProperty("ItemsInIssueAndValue")
    @CCD(
        label = "Items in issue and their value",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String itemsInIssueAndValue;

    @JsonProperty("QuestionsForTribunal")
    @CCD(
        label = "Questions for the tribunal to decide",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String questionsForTribunal;
}
