package org.buddy.kan.infrastructure.web

import jakarta.servlet.FilterChain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse

class UserContextFilterTest {
    private val filter = UserContextFilter()
    private val chain: FilterChain = mock()

    @AfterEach
    fun tearDown() {
        UserContext.clear()
    }

    @Test
    fun `X-User-Id 헤더가 있으면 UserContext에 저장된다`() {
        val request =
            MockHttpServletRequest().apply {
                addHeader("X-User-Id", "alice")
            }
        val response = MockHttpServletResponse()
        var capturedUserId: String? = null

        filter.doFilter(request, response) { _, _ ->
            capturedUserId = UserContext.get()
        }

        assertEquals("alice", capturedUserId)
    }

    @Test
    fun `X-User-Id 헤더가 없으면 anonymous가 기본값이다`() {
        val request = MockHttpServletRequest()
        val response = MockHttpServletResponse()
        var capturedUserId: String? = null

        filter.doFilter(request, response) { _, _ ->
            capturedUserId = UserContext.get()
        }

        assertEquals("anonymous", capturedUserId)
    }

    @Test
    fun `필터 처리 후 UserContext가 초기화된다`() {
        val request =
            MockHttpServletRequest().apply {
                addHeader("X-User-Id", "alice")
            }
        val response = MockHttpServletResponse()

        filter.doFilter(request, response, chain)

        // 필터 이후에는 ThreadLocal이 초기화되어 anonymous 반환
        assertEquals("anonymous", UserContext.get())
    }
}
