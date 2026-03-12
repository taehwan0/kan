package org.buddy.kan.infrastructure.config

import org.buddy.kan.adapter.out.persistence.NoOpHistoryRecorder
import org.buddy.kan.application.port.out.HistoryRecorder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AppConfig {
    @Bean
    fun historyRecorder(): HistoryRecorder = NoOpHistoryRecorder()
}
