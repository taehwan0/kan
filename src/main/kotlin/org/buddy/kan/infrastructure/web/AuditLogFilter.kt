package org.buddy.kan.infrastructure.web

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class AuditLogFilter : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(AuditLogFilter::class.java)
    private val writeMethods = setOf("POST", "PUT", "PATCH", "DELETE")

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        if (request.method !in writeMethods) {
            filterChain.doFilter(request, response)
            return
        }

        val startTime = System.currentTimeMillis()
        filterChain.doFilter(request, response)
        val duration = System.currentTimeMillis() - startTime

        log.info(
            "[AUDIT] userId={} method={} path={} status={} duration={}ms",
            UserContext.get(),
            request.method,
            request.requestURI,
            response.status,
            duration,
        )
    }
}
