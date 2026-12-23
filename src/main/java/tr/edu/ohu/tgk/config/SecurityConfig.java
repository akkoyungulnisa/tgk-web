package tr.edu.ohu.tgk.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/style.css", "/app.js", "/logo.jpg", "/uploads/**", "/admin-giris.html", "/h2-console/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/is-birlikleri/**", "/api/galeri/**", "/api/etkinlikler/**", "/api/ekip/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/iletisim").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/iletisim/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                .requestMatchers("/admin.html").hasRole("ADMIN")
                .anyRequest().permitAll()
            )
            .formLogin(form -> form
                .loginPage("/admin-giris.html")
                .loginProcessingUrl("/api/auth/login")
                .defaultSuccessUrl("/admin.html", true)
                .failureUrl("/admin-giris.html?hata=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessUrl("/index.html")
                .permitAll()
            );

        return http.build();
    }

    static final int MIN_SIFRE_UZUNLUGU = 12;

    // Eskiden application.properties içinde varsayılan olarak duran ve depo geçmişinde açıkça görünen şifre
    private static final String ESKI_VARSAYILAN_SIFRE = "Tgk2026!GucluSifre";

    /**
     * Yönetici şifresi verilmemişse, çok kısaysa ya da eski açık varsayılan şifreyse
     * uygulamanın açılmasını engeller.
     */
    static void yoneticiSifresiniDogrula(String sifre) {
        if (sifre == null || sifre.isBlank()) {
            throw new IllegalStateException(
                    "Yönetici şifresi tanımlı değil. ADMIN_PASSWORD ortam değişkenini en az "
                            + MIN_SIFRE_UZUNLUGU + " karakterlik bir şifreyle verin.");
        }
        if (sifre.length() < MIN_SIFRE_UZUNLUGU) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD en az " + MIN_SIFRE_UZUNLUGU + " karakter olmalı.");
        }
        if (sifre.equals(ESKI_VARSAYILAN_SIFRE)) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD eski varsayılan şifreyle aynı. Bu şifre depo geçmişinde açık; yeni bir şifre seçin.");
        }
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        yoneticiSifresiniDogrula(adminPassword);
        UserDetails admin = User.builder()
                .username(adminUsername)
                .password(encoder.encode(adminPassword))
                .roles("ADMIN")
                .build();
        return new InMemoryUserDetailsManager(admin);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
