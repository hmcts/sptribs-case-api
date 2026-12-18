package uk.gov.hmcts.sptribs.common.config;

import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import feign.codec.Decoder;
import feign.codec.Encoder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uk.gov.hmcts.sptribs.IntegrationTestBase;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

class FeignCodecIT extends IntegrationTestBase {

    @Autowired
    private Encoder feignEncoder;

    @Autowired
    private Decoder feignDecoder;

    @Test
    void shouldSendStringJsonBodiesUnquoted() {
        String query = "{\"query\":{\"match_all\":{}}}";
        RequestTemplate template = new RequestTemplate();
        template.header("Content-Type", "application/json");

        feignEncoder.encode(query, String.class, template);

        assertThat(new String(template.body(), UTF_8)).isEqualTo(query);
    }

    @Test
    void shouldDecodeTextAndJsonBinariesAsRawBytes() throws Exception {
        for (String contentType : List.of("text/plain", "application/json")) {
            byte[] body = "{\"not\": \"parsed\"}".getBytes(UTF_8);

            Object decoded = feignDecoder.decode(response(contentType, body), byte[].class);

            assertThat(decoded).as(contentType).isEqualTo(body);
        }
    }

    @Test
    void shouldDecodeJsonObjectsWithApplicationMapper() throws Exception {
        Object decoded = feignDecoder.decode(response("application/json", "{\"a\":1}".getBytes(UTF_8)), Map.class);

        assertThat(decoded).isEqualTo(Map.of("a", 1));
    }

    private static Response response(String contentType, byte[] body) {
        Map<String, Collection<String>> headers = Map.of("Content-Type", List.of(contentType));
        return Response.builder()
            .status(200)
            .request(Request.create(Request.HttpMethod.GET, "http://localhost/x", Map.of(), null, UTF_8, null))
            .headers(headers)
            .body(body)
            .build();
    }
}
