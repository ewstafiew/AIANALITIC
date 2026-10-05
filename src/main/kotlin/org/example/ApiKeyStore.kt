package org.example

import java.util.concurrent.TimeUnit

/**
 * Хранит последний API ключ DeepSeek в связке ключей macOS (Keychain) через утилиту `security`.
 * На других ОС ключ не сохраняется.
 */
object ApiKeyStore {
    private const val SERVICE = "AIANALITIC DeepSeek API key"
    private const val ACCOUNT = "deepseek"

    private val isMac = System.getProperty("os.name").lowercase().contains("mac")

    /** Сохранённый ключ или пустая строка, если его нет. */
    fun load(): String {
        if (!isMac) return ""
        return run("find-generic-password", "-s", SERVICE, "-a", ACCOUNT, "-w")?.trim().orEmpty()
    }

    /** Сохраняет ключ (перезаписывая прежний). Пустой ключ удаляет сохранённый. */
    fun save(key: String) {
        if (!isMac) return
        if (key.isEmpty()) run("delete-generic-password", "-s", SERVICE, "-a", ACCOUNT)
        else run("add-generic-password", "-U", "-s", SERVICE, "-a", ACCOUNT, "-w", key)
    }

    /** Запускает `security` и возвращает stdout, либо null при ошибке. */
    private fun run(vararg args: String): String? = try {
        val process = ProcessBuilder("/usr/bin/security", *args).redirectErrorStream(false).start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor(10, TimeUnit.SECONDS) && process.exitValue() == 0) output else null
    } catch (e: Exception) {
        null
    }
}
