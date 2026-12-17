package uk.gov.hmcts.sptribs.document.download;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Getter
@Configuration
public class DocumentManagementConfiguration {

    private final List<String> userRoles;

    public DocumentManagementConfiguration(
        @Value("${document_management.userRoles}") List<String> userRoles) {
        this.userRoles = userRoles;
    }
}
