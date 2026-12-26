package com.medicare.config;

import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import com.medicare.repository.UserRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, UserRepository userRepository) throws Exception {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

        Converter<Jwt, AbstractAuthenticationToken> activeAccountConverter = jwt -> {
            boolean active = userRepository.findByEmailIgnoreCase(jwt.getSubject())
                    .filter(com.medicare.entity.User::isActive).isPresent();
            if (!active) throw new BadCredentialsException("Account is inactive or no longer exists");
            return jwtAuthenticationConverter.convert(jwt);
        };

        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/password-reset/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/billing/appointments/*/invoice",
                                "/api/billing/invoices/*/payments").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/billing/invoices").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/billing/**")
                                .hasAnyRole("ADMIN", "PATIENT", "DOCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/dashboard/admin").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/dashboard/**")
                                .hasAnyRole("ADMIN", "PATIENT", "DOCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/doctors/**", "/api/departments/**",
                                "/api/doctor-availability/doctor/**", "/api/doctor-breaks/doctor/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/patients/{id}", "/api/patients/user/{userId}")
                                .hasAnyRole("ADMIN", "PATIENT")
                        .requestMatchers(HttpMethod.PUT, "/api/patients/{id}")
                                .hasAnyRole("ADMIN", "PATIENT")
                        .requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/users/me/password").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/users/me").hasAnyRole("PATIENT", "DOCTOR")
                        .requestMatchers(HttpMethod.PUT, "/api/users/me/deactivate").hasAnyRole("PATIENT", "DOCTOR")
                        .requestMatchers("/api/patients/**", "/api/users/**", "/api/roles/**")
                                .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/appointments")
                                .hasAnyRole("ADMIN", "PATIENT")
                        .requestMatchers(HttpMethod.GET, "/api/appointments/patient/**")
                                .hasAnyRole("ADMIN", "PATIENT")
                        .requestMatchers(HttpMethod.GET, "/api/appointments/doctor/**", "/api/appointments/{id}")
                                .hasAnyRole("ADMIN", "DOCTOR", "PATIENT")
                        .requestMatchers(HttpMethod.PUT, "/api/appointments/*/cancel",
                                "/api/appointments/*/reschedule")
                                .hasAnyRole("ADMIN", "PATIENT", "DOCTOR")
                        .requestMatchers(HttpMethod.PUT, "/api/appointments/*/status")
                                .hasAnyRole("ADMIN", "DOCTOR")
                        .requestMatchers("/api/appointments/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/doctors/**", "/api/departments/**",
                                "/api/doctor-availability/**", "/api/doctor-breaks/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/doctors/**").hasAnyRole("ADMIN", "DOCTOR")
                        .requestMatchers(HttpMethod.PUT, "/api/departments/**",
                                "/api/doctor-availability/**", "/api/doctor-breaks/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/doctors/**", "/api/departments/**",
                                "/api/doctor-availability/**", "/api/doctor-breaks/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/doctors/**", "/api/doctor-availability/**")
                                .hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(activeAccountConverter)))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${medicare.frontend.origin:http://localhost:5173}") String frontendOrigin) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of(frontendOrigin.split(",")).stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    @Bean
    public JwtEncoder jwtEncoder(@Value("${medicare.security.jwt.secret}") String encodedSecret) {
        SecretKey key = jwtSecretKey(encodedSecret);
        return NimbusJwtEncoder.withSecretKey(key).build();
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${medicare.security.jwt.secret}") String encodedSecret) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey(encodedSecret))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    private SecretKey jwtSecretKey(String encodedSecret) {
        byte[] secretBytes;
        try {
            secretBytes = Base64.getDecoder().decode(encodedSecret);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("MEDICARE_JWT_SECRET must be Base64 encoded", exception);
        }
        if (secretBytes.length < 32) {
            throw new IllegalStateException("MEDICARE_JWT_SECRET must decode to at least 32 bytes");
        }
        return new SecretKeySpec(secretBytes, "HmacSHA256");
    }
}
