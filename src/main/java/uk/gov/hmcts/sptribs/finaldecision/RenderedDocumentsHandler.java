package uk.gov.hmcts.sptribs.finaldecision;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJob;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobFailure;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobHandler;
import uk.gov.hmcts.ccd.sdk.doctoolkit.UploadedDoc;

/**
 * Receives every document the doc toolkit renders for this service, telling them apart by key.
 * The toolkit allows one handler per service.
 */
@Component
@RequiredArgsConstructor
public class RenderedDocumentsHandler implements DocJobHandler {

    private final FinalDecisionIssues finalDecisions;

    @Override
    public void completed(DocJob job, UploadedDoc uploaded) {
        if (finalDecisions.handles(job)) {
            finalDecisions.completed(job, uploaded);
        } else {
            throw new IllegalStateException("No document is rendered as " + job.key());
        }
    }

    @Override
    public void failed(DocJob job, DocJobFailure failure) {
        if (finalDecisions.handles(job)) {
            finalDecisions.failed(job, failure);
        }
    }
}
