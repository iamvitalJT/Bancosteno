package com.iamvitaljt.bancosteno.domain.util

import java.net.URLDecoder

object FileNameUtils {
    fun cleanFileName(raw: String?): String {
        if (raw == null || raw.isEmpty()) return ""
        val decoded = try {
            URLDecoder.decode(raw, "UTF-8")
        } catch (e: Exception) {
            raw
        }
        val withoutPrimary = if (decoded.contains(":")) {
            decoded.substringAfterLast(":")
        } else {
            decoded
        }
        return withoutPrimary.substringAfterLast("/").trim()
    }
}
