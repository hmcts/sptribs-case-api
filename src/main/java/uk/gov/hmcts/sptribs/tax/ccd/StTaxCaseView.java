package uk.gov.hmcts.sptribs.tax.ccd;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.CaseView;
import uk.gov.hmcts.ccd.sdk.CaseViewRequest;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

/**
 * How CCD reads a Tax case back.
 *
 * <p>This case type is decentralised, so CCD holds only a pointer and asks the service for
 * the case data. Everything is a field on the case data, so the stored case is returned as
 * it is.
 */
@Component
public class StTaxCaseView implements CaseView<StTaxCaseData, StTaxState> {

    @Override
    public StTaxCaseData getCase(final CaseViewRequest<StTaxState> request,
                                 final StTaxCaseData blobCase) {
        return blobCase;
    }
}
