package kz.sdu.clubs.accounts;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(AppUserRepository repository) {
        return email -> {
            AppUser account = repository.findByEmail(email)
                .orElseThrow(() ->
                    new UsernameNotFoundException("Account not approved")
                );

            return User.withUsername(account.getEmail())
                .password(account.getPasswordHash())
                .roles(account.getRole().name())
                .build();
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        return http
            .cors(Customizer.withDefaults())
            // The React client sends credentials explicitly on every request.
            // This preview does not use cookie-based sessions.
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .requestCache(cache -> cache.disable())
            .formLogin(form -> form.disable())
            .logout(logout -> logout.disable())
            .httpBasic(basic -> basic
                .authenticationEntryPoint((request, response, error) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"message\":\"Invalid email or password\"}"
                    );
                })
            )
            .exceptionHandling(errors -> errors
                .accessDeniedHandler((request, response, error) -> {
                    response.setStatus(403);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"message\":\"You do not have permission\"}"
                    );
                })
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers("/api/auth/me").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/meetings", "/api/meetings/**")
                    .hasAnyRole("CLUB_HEAD", "MEMBER")
                .requestMatchers("/api/meetings", "/api/meetings/**")
                    .hasRole("CLUB_HEAD")
                .requestMatchers(HttpMethod.GET, "/api/rooms", "/api/room-requests")
                    .hasAnyRole("CLUB_HEAD", "MEMBER", "ROOM_COORDINATOR")
                .requestMatchers("/api/room-requests/meetings", "/api/room-requests/meetings/**").hasRole("CLUB_HEAD")
                .requestMatchers("/api/events", "/api/events/**").hasAnyRole("STUDENT","MEMBER","CANDIDATE","CLUB_HEAD")
                .requestMatchers(HttpMethod.POST, "/api/room-requests")
                    .hasRole("CLUB_HEAD")
                .requestMatchers(HttpMethod.POST, "/api/room-requests/*/approve", "/api/room-requests/*/reject")
                    .hasRole("ROOM_COORDINATOR")
                .requestMatchers(HttpMethod.GET, "/api/clubs").authenticated()
                .requestMatchers("/api/announcements", "/api/announcements/**").hasAnyRole("CLUB_HEAD", "MEMBER")
                .requestMatchers("/api/interviews", "/api/interviews/**").hasAnyRole("CLUB_HEAD", "CANDIDATE")
                .requestMatchers("/api/budgets/**").hasAnyRole("CLUB_HEAD", "FINANCE_STAFF")
                .anyRequest().denyAll()
            )
            .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(List.of("http://localhost:5173"));
        config.setAllowedMethods(
            List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );
        config.setAllowedHeaders(
            List.of("Authorization", "Content-Type", "Accept")
        );

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
