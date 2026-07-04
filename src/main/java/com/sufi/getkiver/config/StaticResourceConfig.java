package com.sufi.getkiver.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

	@Value("${app.upload.public-dir:uploads/public}")
	private String publicDir;

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		String location = Path.of(publicDir).toAbsolutePath().normalize().toUri().toString();
		registry.addResourceHandler("/uploads/public/**").addResourceLocations(location);
	}
}
