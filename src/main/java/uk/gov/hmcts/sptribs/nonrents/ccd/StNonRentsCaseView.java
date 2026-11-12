package uk.gov.hmcts.sptribs.nonrents.ccd;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.CaseView;
import uk.gov.hmcts.ccd.sdk.CaseViewRequest;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

/**
 * How CCD reads a Non-Rents case back.
 *
 * <p>This case type is decentralised, so CCD holds only a pointer and asks the service for
 * the case data. Everything is a field on the case data, so the stored case is returned as
 * it is.
 */
@Component
public class StNonRentsCaseView implements CaseView<StNonRentsCaseData, StNonRentsState> {

    @Override
    public StNonRentsCaseData getCase(final CaseViewRequest<StNonRentsState> request,
                                      final StNonRentsCaseData blobCase) {
        return blobCase;
    }
}
