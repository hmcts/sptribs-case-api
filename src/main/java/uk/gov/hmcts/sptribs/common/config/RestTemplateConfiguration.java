package uk.gov.hmcts.sptribs.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import static org.springframework.http.MediaType.APPLICATION_JSON;

@Configuration
public class RestTemplateConfiguration {

    // required as a dependency of document-management-client
    @Bean
    @SuppressWarnings("removal")
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        // Spring Framework 7 defaults the JSON converter to Jackson 3; keep the Jackson 2 wire format of Boot 3.
        restTemplate.getMessageConverters().replaceAll(converter ->
            converter.getSupportedMediaTypes().contains(APPLICATION_JSON)
                && !(converter instanceof MappingJackson2HttpMessageConverter)
                ? new MappingJackson2HttpMessageConverter() : converter);
        return restTemplate;
    }
}
