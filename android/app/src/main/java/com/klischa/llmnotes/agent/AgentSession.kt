package com.klischa.llmnotes.agent

import com.klischa.llmnotes.AgentStepLog

/**
 * Состояние одного прогона агента (одного хода пользователя).
 *
 * Этап 0: сюда вынесены изменяемые переменные, которые раньше жили локально
 * внутри LLMViewModel.sendMessage. Поведение сохранено 1:1: цикл всё ещё
 * управляется из LLMViewModel, но состояние больше не размазано по ветвям
 * облако/локо.
 */
class AgentSession(
    /** Максимум шагов агента за прогон (1, если агент выключен). */
    var maxSteps: Int = AgentEngine.MAX_AGENT_STEPS
) {

    /** Журнал шагов агента (инструменты, статусы, вывод). */
    val steps: MutableList<AgentStepLog> = mutableListOf()

    /** Суммарное число сгенерированных токенов за прогон. */
    var totalTokens: Int = 0

    /** Текст последнего шага (до очистки tool_call-блоков). */
    var finalStepText: String = ""

    /** Накопленные части обрезанного по лимиту ответа. */
    var accumulatedAnswerParts: StringBuilder = StringBuilder()

    /** Время старта прогона (мс). */
    val startTime: Long = System.currentTimeMillis()

    /** Сколько раз подряд модель выдала некорректный/пустой ответ. */
    var consecutiveRecoveries: Int = 0

    /** Уже использовали попытку дописать ответ, оборванный по длине. */
    var lengthContinuationUsed: Boolean = false

    fun elapsedSec(): Float = (System.currentTimeMillis() - startTime) / 1000f

    fun speed(elapsedSec: Float = elapsedSec()): Float =
        if (elapsedSec > 0.05f) totalTokens / elapsedSec else 0.0f

    fun resetRecoveries() {
        consecutiveRecoveries = 0
    }

    fun clearAccumulatedAnswer() {
        accumulatedAnswerParts = StringBuilder()
    }
}
