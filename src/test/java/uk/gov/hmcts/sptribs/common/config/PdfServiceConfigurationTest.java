package uk.gov.hmcts.sptribs.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import uk.gov.hmcts.sptribs.common.service.PdfServiceClient;

import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PdfServiceConfigurationTest {

    @Test
    void shouldPostTemplateAndValuesInPdfServiceV2Format() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        PdfServiceConfiguration configuration = new PdfServiceConfiguration();
        ReflectionTestUtils.setField(configuration, "pdfApiUrl", "http://pdf-service");
        PdfServiceClient client = configuration.pdfServiceClient(restTemplate, new ObjectMapper());

        server.expect(requestTo("http://pdf-service/pdfs"))
            .andExpect(method(POST))
            .andExpect(header("Content-Type", "application/vnd.uk.gov.hmcts.pdf-service.v2+json;charset=UTF-8"))
            .andExpect(content().json("""
                {"template": "<p>{{ name }}</p>", "values": {"name": "Test"}}
                """, true))
            .andRespond(withSuccess("pdf".getBytes(UTF_8), MediaType.APPLICATION_PDF));

        byte[] pdf = client.generateFromHtml("<p>{{ name }}</p>".getBytes(UTF_8), Map.of("name", "Test"));

        assertThat(pdf).isEqualTo("pdf".getBytes(UTF_8));
        server.verify();
    }
}
