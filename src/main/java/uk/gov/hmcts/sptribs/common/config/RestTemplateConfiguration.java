package uk.gov.hmcts.sptribs.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfiguration {

    // required as a dependency of document-management-client
    @Bean
    @SuppressWarnings("removal")
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        // Spring Framework 7 defaults to Jackson 3; keep the Jackson 2 wire format that Boot 3 produced.
        restTemplate.getMessageConverters().replaceAll(converter -> converter instanceof JacksonJsonHttpMessageConverter
            ? new MappingJackson2HttpMessageConverter() : converter);
        return restTemplate;
    }
}
