package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What an appeal is about; it drives the default track.
 */
@Getter
@AllArgsConstructor
public enum StTaxAppealSubject implements HasLabel {

    LATE_FILING_PENALTY("Late filing penalty"),

    LATE_PAYMENT_PENALTY("Late payment penalty"),

    VAT_DEFAULT_SURCHARGE("VAT default surcharge"),

    INACCURACY_PENALTY("Inaccuracy penalty"),

    TAX_ASSESSMENT("Tax assessment"),

    RESTORATION("Restoration of seized goods"),

    OTHER("Other");

    private final String label;
}
