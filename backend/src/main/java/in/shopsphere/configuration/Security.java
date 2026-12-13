package in.shopsphere.configuration;

import in.shopsphere.repository.Store;
import in.shopsphere.security.*;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class Security {
  @Bean
  BCryptPasswordEncoder passwords() {
    return new BCryptPasswordEncoder(11);
  }

  @Bean
  SecurityFilterChain chain(HttpSecurity h, Store db, Tokens t) throws Exception {
    return h.csrf(c -> c.disable())
        .cors(c -> c.disable())
        .logout(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .addFilterBefore(new Gate(db, t), UsernamePasswordAuthenticationFilter.class)
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint((q, r, x) -> Gate.reject(r, 401, "Sign in to continue."))
                    .accessDeniedHandler((q, r, x) -> Gate.reject(r, 403, "Access denied.")))
        .authorizeHttpRequests(
            a ->
                a.requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/products/**",
                        "/api/categories/**",
                        "/api/brands",
                        "/api/offers")
                    .permitAll()
                    .requestMatchers(
                        "/api/auth/**", "/api/quote", "/api/newsletter", "/api/assistant")
                    .permitAll()
                    .requestMatchers("/api/**")
                    .authenticated()
                    .anyRequest()
                    .permitAll())
        .build();
  }
}
