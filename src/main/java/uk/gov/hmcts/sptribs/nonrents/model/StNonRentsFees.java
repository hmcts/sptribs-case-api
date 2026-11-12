package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import java.time.LocalDate;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.MoneyGBP;

/**
 * Application and hearing fees.
 *
 * <p>The amounts are set from the application type when the case is created. A fee left unpaid
 * deems the application withdrawn; for the hearing fee, only after a reminder.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsFees {

    @JsonProperty("ApplicationFeeAmount")
    @CCD(
        label = "Application fee",
        typeOverride = MoneyGBP,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String applicationFeeAmount;

    @JsonProperty("ApplicationFeeStatus")
    @CCD(
        label = "Application fee status",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsApplicationFeeStatus",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsApplicationFeeStatus applicationFeeStatus;

    @JsonProperty("HelpWithFeesReference")
    @CCD(
        label = "Help with fees reference",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String helpWithFeesReference;

    @JsonProperty("NoticeToPayDate")
    @CCD(
        label = "Date notice to pay was sent",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate noticeToPayDate;

    @JsonProperty("HearingFeeAmount")
    @CCD(
        label = "Hearing fee",
        typeOverride = MoneyGBP,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String hearingFeeAmount;

    @JsonProperty("HearingFeeStatus")
    @CCD(
        label = "Hearing fee status",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsHearingFeeStatus hearingFeeStatus;

    @JsonProperty("HearingFeeAction")
    @CCD(
        label = "What has happened with the hearing fee?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsHearingFeeAction",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsHearingFeeAction hearingFeeAction;

    @JsonProperty("HearingFeeRequestedDate")
    @CCD(
        label = "Date the hearing fee was requested",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate hearingFeeRequestedDate;

    @JsonProperty("HearingFeeReminderDate")
    @CCD(
        label = "Date a hearing fee reminder was sent",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate hearingFeeReminderDate;
}
