package hr.telekom.wifi.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Builds the {@link RestClient} used to call the WiFi platform SOAP endpoint,
 * with connect/read timeouts sourced from {@link PlatformProperties}.
 */
@Configuration
@EnableConfigurationProperties(PlatformProperties.class)
public class RestClientConfig {

    @Bean
    public RestClient platformRestClient(PlatformProperties properties) {
        // SimpleClientHttpRequestFactory (HttpURLConnection) is used deliberately:
        // it streams the raw response body reliably for the exchange()-based SOAP
        // client, avoiding content-negotiation quirks seen with the JDK HttpClient.
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) properties.connectTimeout().toMillis());
        requestFactory.setReadTimeout((int) properties.readTimeout().toMillis());
        return RestClient.builder()
                .baseUrl(properties.url())
                .requestFactory(requestFactory)
                .build();
    }
}
