package itu.ecole.dev.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(autorisations -> autorisations
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/login", "/error")
                        .permitAll()
                        // Les espaces métier sont réservés aux rôles qui les traitent.
                        .requestMatchers("/consultations/**", "/bons-commande/**")
                        .hasAnyRole("ACHETEUR", "DIRECTEUR")
                        .requestMatchers("/receptions/**", "/retours/**")
                        .hasAnyRole("MAGASINIER", "DIRECTEUR")
                        .requestMatchers("/factures/*/exception")
                        .hasRole("DIRECTEUR")
                        .requestMatchers("/factures/**", "/paiements/**", "/avoirs/**")
                        .hasAnyRole("FINANCE", "DIRECTEUR")
                        .requestMatchers("/approbations/regles/**")
                        .hasRole("DIRECTEUR")
                        .requestMatchers("/approbations/**")
                        .hasAnyRole("FINANCE", "DIRECTEUR", "ACHETEUR")
                        .anyRequest().authenticated())
                .formLogin(connexion -> connexion
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/demandes-achat", true)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(deconnexion -> deconnexion
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                .csrf(Customizer.withDefaults());
        return http.build();
    }
}
