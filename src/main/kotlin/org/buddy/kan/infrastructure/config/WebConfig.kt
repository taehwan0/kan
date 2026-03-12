package org.buddy.kan.infrastructure.config

import org.buddy.kan.infrastructure.web.AutoArchiveInterceptor
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class WebConfig(
    private val autoArchiveInterceptor: AutoArchiveInterceptor,
) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(autoArchiveInterceptor)
            .addPathPatterns(
                "/api/boards/*/tickets/**",
                "/api/boards/*/columns/**",
                "/api/boards/*/milestones/**",
                "/api/boards/*/labels/**",
            )
    }
}
