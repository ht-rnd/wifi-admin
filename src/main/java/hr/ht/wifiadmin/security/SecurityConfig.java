package hr.ht.wifiadmin.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import hr.ht.wifiadmin.api.dto.ErrorBody;
import hr.ht.wifiadmin.api.dto.ErrorCodes;
import hr.ht.wifiadmin.logging.RequestLoggingFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

/**
 * Sigurnost API-ja: svaki zahtjev mora imati HTTP Basic autentikaciju.
 *
 * <ul>
 *   <li>Korisnici dolaze iz konfiguracije ({@link ApiUsersProperties}), lozinke su BCrypt hashevi.</li>
 *   <li>Bez sesija i kolačića (stateless) pa CSRF zaštita nije potrebna.</li>
 *   <li>Neautenticiran zahtjev dobiva 401 s istim {@link ErrorBody} formatom kao ostale greške.</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties(ApiUsersProperties.class)
public class SecurityConfig {

    private static final String ROLE_API_CLIENT = "API_CLIENT";
    private static final String FRONTEND_REQUEST_MARKER = "XMLHttpRequest";

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, AuthenticationEntryPoint entryPoint) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .anyRequest().hasRole(ROLE_API_CLIENT))
                .httpBasic(basic -> basic.authenticationEntryPoint(entryPoint))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(entryPoint))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                // unutar security lanca da bi znao korisnika i vidio i odbijene (401) zahtjeve
                .addFilterBefore(new RequestLoggingFilter(), BasicAuthenticationFilter.class)
                .build();
    }

    @Bean
    UserDetailsService apiUsers(ApiUsersProperties properties) {
        UserDetails[] users = properties.users().stream()
                .map(user -> User.withUsername(user.username())
                        .password(user.password())
                        .roles(ROLE_API_CLIENT)
                        .build())
                .toArray(UserDetails[]::new);
        return new InMemoryUserDetailsManager(users);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    AuthenticationEntryPoint unauthorizedJsonResponse(ObjectMapper objectMapper) {
        return (request, response, authException) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            // Na ovo zaglavlje preglednik otvara svoj prozor za prijavu; frontend ima vlastitu prijavu pa ga ne dobiva.
            if (!FRONTEND_REQUEST_MARKER.equals(request.getHeader("X-Requested-With"))) {
                response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"wifi-admin\"");
            }
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(),
                    new ErrorBody("Potrebna je autentikacija (HTTP Basic)", ErrorCodes.UNAUTHORIZED));
        };
    }
}
