package cz.cvut.fit.hybledav.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuration class for web UI.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    LocalStorageConfig localStorageConfig;

    /**
     * Adds resource handlers for serving static resources.
     *
     * @param registry the ResourceHandlerRegistry to configure
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/files/**")
                .addResourceLocations("file:" + localStorageConfig.getParentDir().toAbsolutePath() + "/");
    }
}