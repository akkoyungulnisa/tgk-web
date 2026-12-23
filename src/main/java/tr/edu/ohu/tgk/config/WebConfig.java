package tr.edu.ohu.tgk.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;
import tr.edu.ohu.tgk.service.GorselDepolama;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.Locale;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(
                        "http://localhost:8080",
                        "https://teknolojivegelisimkulubu.com",
                        "https://www.teknolojivegelisimkulubu.com"
                )
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .allowCredentials(true);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String mutlakYol = Paths.get(uploadDir).toAbsolutePath().toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(mutlakYol)
                .resourceChain(false)
                .addResolver(new YalnizcaGorselResolver());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Yüklenen dosya bir şekilde tarayıcıda belge olarak açılsa bile betik çalıştıramasın
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                response.setHeader("Content-Security-Policy", "default-src 'none'; sandbox");
                return true;
            }
        }).addPathPatterns("/uploads/**");
    }

    /** /uploads altından yalnızca görsel uzantılı dosyaları sunar; .html, .svg vb. 404 döner. */
    static final class YalnizcaGorselResolver extends PathResourceResolver {
        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            String kucuk = resourcePath.toLowerCase(Locale.ROOT);
            if (GorselDepolama.SUNULABILIR_UZANTILAR.stream().noneMatch(kucuk::endsWith)) {
                return null;
            }
            return super.getResource(resourcePath, location);
        }
    }
}
