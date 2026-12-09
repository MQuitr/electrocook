package ru.mquitr.electrocookv2.data.network

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/** Проверка без DNS-запросов. HTTP нужен только для локального стенда. */
object ServerAddress {

    fun normalize(input: String): String {
        val value = input.trim()
        require(value.length in 1..2048) { "Некорректная длина адреса сервера" }
        val uri = try {
            URI(value)
        } catch (_: URISyntaxException) {
            throw IllegalArgumentException("Некорректный адрес сервера")
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "http" || scheme == "https") {
            "Укажите адрес с http:// или https://"
        }
        val host = uri.host?.lowercase(Locale.ROOT)
        require(!host.isNullOrEmpty()) { "Укажите корректное имя или IP-адрес сервера" }
        require(uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null) {
            "Адрес не должен содержать логин, пароль, параметры или фрагмент"
        }
        require(uri.rawPath == "" || uri.rawPath == "/") {
            "Укажите только адрес и порт сервера, без пути API"
        }
        val port = uri.port
        require(port == -1 || port in 1..65535) { "Некорректный порт сервера" }
        val portSuffix = if (port == -1) "" else ":$port"
        require(uri.rawAuthority.equals(host + portSuffix, ignoreCase = true)) {
            "Некорректный адрес или порт сервера"
        }

        if (scheme == "http") {
            require(host == "localhost" || host == "[::1]" || isLocalIpv4(host)) {
                "Для внешних адресов используйте HTTPS; HTTP доступен только для локальных IP"
            }
        }
        // Не разрешаем имя localhost через DNS для незашифрованного запроса.
        val normalizedHost = if (scheme == "http" && host == "localhost") "127.0.0.1" else host
        return "$scheme://$normalizedHost$portSuffix"
    }

    private fun isLocalIpv4(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        val numbers = parts.map { part ->
            val number = part.toIntOrNull() ?: return false
            if (number !in 0..255 || number.toString() != part) return false
            number
        }
        val (first, second) = numbers
        return first == 10 || first == 127 ||
            (first == 172 && second in 16..31) ||
            (first == 192 && second == 168)
    }
}
