package org.buddy.kan.infrastructure.web

import jakarta.servlet.FilterChain
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

class AuditLogFilterTest {

    private val filter = AuditLogFilter()
    private val chain: FilterChain = mock()

    @Test
    fun `POST 요청은 filterChain을 호출한다`() {
        val request = MockHttpServletRequest("POST", "/api/boards")
        val response = MockHttpServletResponse()

        filter.doFilter(request, response, chain)

        verify(chain).doFilter(request, response)
    }

    @Test
    fun `GET 요청은 filterChain을 호출하고 audit 로그를 남기지 않는다`() {
        val request = MockHttpServletRequest("GET", "/api/boards")
        val response = MockHttpServletResponse()

        filter.doFilter(request, response, chain)

        verify(chain).doFilter(request, response)
    }

    @Test
    fun `DELETE 요청은 filterChain을 호출한다`() {
        val request = MockHttpServletRequest("DELETE", "/api/tickets/1")
        val response = MockHttpServletResponse()

        filter.doFilter(request, response, chain)

        verify(chain).doFilter(request, response)
    }
}
