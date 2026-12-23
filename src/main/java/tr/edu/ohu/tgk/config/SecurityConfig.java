package tr.edu.ohu.tgk.config;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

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
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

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
            // CSRF açık: token XSRF-TOKEN çerezinde; JS istekleri X-XSRF-TOKEN başlığıyla,
            // klasik formlar (giriş/çıkış) gizli _csrf alanıyla geri gönderir (bkz. static/csrf.js).
            // Token sayfa gövdesine yazılmadığı için maskesiz (plain) işleyici kullanılıyor.
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
            )
            .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
            .authorizeHttpRequests(auth -> auth
                // Herkese açık sayfalar ve dosyalar (açık izin listesi)
                .requestMatchers(HttpMethod.GET,
                        "/", "/index.html", "/admin-giris.html",
                        "/style.css", "/app.js", "/csrf.js", "/logo.jpg", "/favicon.ico",
                        "/uploads/**").permitAll()
                .requestMatchers("/error").permitAll()
                // Sağlık kontrolü (Render, Docker HEALTHCHECK, ön yüzün /health sayfası)
                .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                // Herkese açık API
                .requestMatchers(HttpMethod.GET, "/api/is-birlikleri/**", "/api/galeri/**", "/api/etkinlikler/**", "/api/ekip/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/iletisim").permitAll()
                // Yönetici
                .requestMatchers(HttpMethod.GET, "/api/iletisim/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/admin.html").hasRole("ADMIN")
                // Listede olmayan her istek reddedilir; yeni uçlar bilinçli olarak eklenmeli
                .anyRequest().denyAll()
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

    /**
     * CSRF token'ı varsayılan olarak ihtiyaç duyulana kadar üretilmez. Bu filtre her istekte token'ı
     * yükler ki XSRF-TOKEN çerezi sayfa ilk açıldığında (ve girişten sonra yenilendiğinde) gönderilsin.
     */
    static final class CsrfCookieFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (token != null) {
                token.getToken();
            }
            chain.doFilter(request, response);
        }
    }
}
