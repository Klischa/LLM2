package com.klischa.llmnotes.agent

/**
 * Этап 0: константы и текстовые «нуджи» агентного цикла.
 *
 * Раньше они были размазаны по LLMViewModel.sendMessage (облачная и локальная
 * ветки дублировали формулировки). Поведение сохранено 1:1.
 */
object AgentEngine {

    const val MAX_AGENT_STEPS = 20
    const val MAX_CONSECUTIVE_RECOVERIES = 2

    /** Заглушка рассуждения в истории (строгое чередование user/assistant). */
    const val THINKING_DONE_PLACEHOLDER = "(рассуждение завершено)"
    const val MALFORMED_PLACEHOLDER = "(некорректный вызов инструмента)"

    /** Теги текстового протокола вызова инструмента. */
    const val TOOL_CALL_OPEN = "<tool_call>"
    const val TOOL_CALL_CLOSE = "</tool_call>"

    /** Пример блока вызова инструмента (для нуджей восстановления). */
    private const val EXAMPLE_BLOCK = """{"tool": "имя", "args": {...}}"""
    private const val EXAMPLE_BLOCK_SHORT = """{"tool": "...", "args": {...}}"""

    /** Подсказка про экранирование в JSON. */
    private const val ESCAPE_HINT = """(экранируй переносы строк как \n и кавычки как \")"""

    /** Наблюдение после выполнения инструментов — облачный контур. */
    fun observationPromptRemote(observation: String): String =
        observation + "\n\n" +
            "Проанализируй результат и продолжи выполнение задачи " +
            "(вызови следующий инструмент через $TOOL_CALL_OPEN, если нужно) " +
            "или дай итоговый ответ пользователю на русском языке."

    /** Наблюдение после выполнения инструментов — локальный контур (короче). */
    fun observationPromptLocal(observation: String): String =
        observation.take(4000) +
            "\n\nПродолжи задачу или ответь пользователю на русском языке."

    /** Модель вызвала инструмент с битым JSON (облачный контур). */
    fun malformedToolCallNudge(reason: String?): String =
        "Ошибка разбора $TOOL_CALL_OPEN: " + (reason ?: "некорректный JSON") + ". " +
            "Повтори вызов инструмента в строго валидном JSON внутри " +
            "$TOOL_CALL_OPEN$EXAMPLE_BLOCK$TOOL_CALL_CLOSE $ESCAPE_HINT. Не пиши лишних тегов."

    /** Короткая версия того же нуджа для локальной модели. */
    fun malformedToolCallNudgeLocal(reason: String?): String =
        "Ошибка формата $TOOL_CALL_OPEN (" + (reason ?: "некорректный JSON") + "). " +
            "Повтори вызов инструмента в валидном JSON: " +
            "$TOOL_CALL_OPEN$EXAMPLE_BLOCK_SHORT$TOOL_CALL_CLOSE."

    /** Модель закончила рассуждение, но не дала ни вызова инструмента, ни ответа. */
    fun thinkingDoneNudgeRemote(lengthLimitHit: Boolean): String =
        if (lengthLimitHit) {
            "Твои рассуждения оборвались по лимиту длины ответа. " +
                "Сразу вызови нужный инструмент через $TOOL_CALL_OPEN или кратко ответь пользователю на русском языке."
        } else {
            "Ты завершил рассуждение, но не вызвал инструмент и не написал ответ пользователю. " +
                "Если нужно выполнить действие — выведи валидный блок " +
                "$TOOL_CALL_OPEN$EXAMPLE_BLOCK_SHORT$TOOL_CALL_CLOSE, " +
                "иначе дай понятный итоговый ответ пользователю на русском языке."
        }

    fun thinkingDoneNudgeLocal(): String =
        "Дай итоговый ответ пользователю на русском языке или вызови инструмент через $TOOL_CALL_OPEN."

    /** Просьба дописать ответ, оборванный по лимиту длины. */
    fun lengthContinuationNudge(): String =
        "Твой ответ оборвался из-за лимита длины. Продолжи строго с того места, " +
            "где остановился, не повторяя уже написанное."

    /** Просьба подвести итог, когда достигнут лимит шагов. */
    fun stepsLimitSummaryNudge(maxSteps: Int): String =
        "Достигнут лимит шагов агента ($maxSteps). Не вызывай больше инструменты — " +
            "кратко подведи итог выполненных действий и укажи, что осталось сделать, на русском языке."
}
