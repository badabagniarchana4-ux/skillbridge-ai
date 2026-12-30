package com.example.data

import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.InvalidLocationException
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.SerializationException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import org.json.JSONException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

internal val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
internal val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val API_KEY_REDACT_REGEX = Regex("AIza[0-9A-Za-z_\\-]{20,}")
private val BEARER_REDACT_REGEX = Regex("(?i)(bearer\\s+)[0-9A-Za-z._\\-]+")

internal val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val APP_CHECK_OR_AUTH_PHRASES = listOf(
    "app check",
    "appcheck",
    "attestation",
    "unauthenticated",
    "permission_denied",
    "permission denied",
    "forbidden",
    "debug token",
)

internal class GeminiDiagnosticException(
    val userMessage: String,
    cause: Throwable? = null
) : RuntimeException(userMessage, cause)

/**
 * Maps Firebase AI Logic exceptions (including UnknownException wrapping a real
 * cause with the generic "Something unexpected happened." message) into clear,
 * actionable user-facing diagnostics without exposing secrets or tokens.
 */
internal object GeminiErrorFormatter {

    fun isTransientAiFailure(error: Throwable): Boolean {
        if (error is CancellationException && error !is TimeoutCancellationException) {
            return false
        }
        val chain = causeChain(error)
        if (chain.any {
                it is InvalidAPIKeyException ||
                    it is PermissionMissingException ||
                    it is ServiceDisabledException ||
                    it is APINotConfiguredException ||
                    it is UnsupportedUserLocationException ||
                    it is InvalidLocationException ||
                    it is PromptBlockedException ||
                    it is ContentBlockedException
            }
        ) {
            return false
        }
        val combinedMessage = chain.mapNotNull { it.message }.joinToString(" ").lowercase()
        if (APP_CHECK_OR_AUTH_PHRASES.any { it in combinedMessage } ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage)
        ) {
            return false
        }
        if (chain.any {
                it is TimeoutCancellationException ||
                    it is RequestTimeoutException ||
                    it is QuotaExceededException ||
                    it is SocketTimeoutException ||
                    it is UnknownHostException ||
                    it is ConnectException
            }
        ) {
            return true
        }
        if (chain.any { it is ServerException }) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in combinedMessage }
        }
        if (chain.any { it is IOException && it !is SSLException }) {
            return true
        }
        if (isTruncatedResponseError(chain, combinedMessage)) {
            return true
        }
        return false
    }

    fun format(error: Throwable, stageLabel: String = "root cause analysis"): String {
        if (error is GeminiDiagnosticException) {
            return error.userMessage
        }

        val chain = causeChain(error)
        // Find the most informative non-wrapper cause (skip UnknownException's generic wrapper message).
        val unwrappedCause = chain.lastOrNull { it !is UnknownException }
            ?: chain.firstOrNull { !it.message.isNullOrBlank() && !isGenericUnknownMessage(it.message) }
            ?: error

        val combinedLower = chain.mapNotNull { it.message }.joinToString(" | ").lowercase()
        val detail = extractCleanDetail(chain, unwrappedCause)

        return when {
            chain.any { it is TimeoutCancellationException || it is RequestTimeoutException || it is SocketTimeoutException } ->
                "Gemini timed out during $stageLabel. Check your network connection and tap Retry."

            chain.any { it is QuotaExceededException } ||
                TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedLower) && "429" in combinedLower ||
                "resource_exhausted" in combinedLower ||
                "quota" in combinedLower ||
                "rate limit" in combinedLower ->
                "Gemini quota or rate limit was reached during $stageLabel. Please wait a moment and tap Retry."

            chain.any { it is ServiceDisabledException || it is APINotConfiguredException } ->
                "Firebase AI Logic is not enabled or configured for this project${suffix(detail)}. Please complete Firebase AI Logic setup and retry."

            chain.any { it is InvalidAPIKeyException || it is PermissionMissingException } ->
                "Firebase AI Logic rejected authentication${suffix(detail)}. Verify Firebase setup and App Check configuration, then retry."

            APP_CHECK_OR_AUTH_PHRASES.any { it in combinedLower } ||
                Regex("\\b(?:401|403)\\b").containsMatchIn(combinedLower) ->
                "App Check or authorization failed during $stageLabel${suffix(detail)}. In debug preview, ensure the app runs with a registered App Check debug token, then tap Retry."

            chain.any { it is UnsupportedUserLocationException || it is InvalidLocationException } ->
                "Gemini is unavailable for the current region or location setting${suffix(detail)}."

            chain.any { it is ResponseStoppedException } ->
                "Gemini stopped early before finishing the $stageLabel response (output token limit reached). Tap Retry to try again."

            chain.any { it is PromptBlockedException || it is ContentBlockedException } ->
                "Gemini safety filters blocked the $stageLabel request. Try reviewing a different question or retrying."

            isTruncatedResponseError(chain, combinedLower) ->
                "Gemini's response stream was interrupted before completing during $stageLabel. Check your connection and tap Retry."

            chain.any { it is SerializationException || isKotlinxSerializationError(it) || it is JSONException } ->
                "Gemini returned a response in an unexpected format during $stageLabel${suffix(detail)}. Tap Retry to regenerate."

            chain.any { it is ServerException } -> when {
                Regex("\\b400\\b").containsMatchIn(combinedLower) || "invalid_argument" in combinedLower ->
                    "Gemini rejected the $stageLabel request configuration (HTTP 400)${suffix(detail)}."
                TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedLower) ||
                    TRANSIENT_SERVER_ERROR_PHRASES.any { it in combinedLower } ->
                    "Gemini is temporarily busy or unavailable during $stageLabel. Please wait a moment and tap Retry."
                else ->
                    "Gemini server error during $stageLabel${suffix(detail)}. Please tap Retry."
            }

            chain.any { it is UnknownHostException || it is ConnectException || it is SSLException || it is IOException } ->
                "Network error contacting Gemini during $stageLabel (${unwrappedCause.javaClass.simpleName}${suffix(detail)}). Check your internet connection and tap Retry."

            error is IllegalArgumentException && !error.message.isNullOrBlank() ->
                sanitize(error.message!!)

            error is IllegalStateException && !error.message.isNullOrBlank() && !isGenericUnknownMessage(error.message) ->
                sanitize(error.message!!)

            else -> {
                val typeLabel = unwrappedCause.javaClass.simpleName.ifBlank { "Error" }
                "Gemini request failed during $stageLabel ($typeLabel${suffix(detail)}). Check your connection and Firebase AI Logic setup, then tap Retry."
            }
        }
    }

    fun formatCauseSummary(error: Throwable): String {
        return causeChain(error).joinToString(" -> ") { t ->
            "${t.javaClass.name}: ${sanitize(t.message.orEmpty())}"
        }
    }

    private fun causeChain(error: Throwable): List<Throwable> {
        val result = mutableListOf<Throwable>()
        var current: Throwable? = error
        var guard = 0
        while (current != null && guard < 8 && current !in result) {
            result.add(current)
            current = current.cause
            guard++
        }
        return result
    }

    private fun extractCleanDetail(chain: List<Throwable>, fallback: Throwable): String {
        val candidate = chain.asReversed()
            .firstOrNull { !it.message.isNullOrBlank() && !isGenericUnknownMessage(it.message) }
            ?.message
            ?: fallback.message?.takeUnless { isGenericUnknownMessage(it) }
            ?: return ""
        return sanitize(candidate).take(180)
    }

    private fun isGenericUnknownMessage(message: String?): Boolean {
        val normalized = message?.trim()?.lowercase() ?: return true
        return normalized.isBlank() ||
            normalized == "something unexpected happened." ||
            normalized == "something unexpected happened"
    }

    private fun sanitize(raw: String): String {
        return raw
            .replace(API_KEY_REDACT_REGEX, "[REDACTED_KEY]")
            .replace(BEARER_REDACT_REGEX, "$1[REDACTED]")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isKotlinxSerializationError(error: Throwable): Boolean {
        var cls: Class<*>? = error.javaClass
        var guard = 0
        while (cls != null && guard < 8) {
            val name = cls.name
            if (name.startsWith("kotlinx.serialization.") &&
                (name.endsWith("SerializationException") ||
                    name.endsWith("JsonDecodingException") ||
                    name.endsWith("JsonEncodingException"))
            ) {
                return true
            }
            cls = cls.superclass
            guard++
        }
        return false
    }

    private fun isTruncatedResponseError(chain: List<Throwable>, combinedLower: String): Boolean {
        val isSerializationIssue = chain.any {
            it is SerializationException || isKotlinxSerializationError(it)
        }
        if (!isSerializationIssue) return false
        return "eof" in combinedLower ||
            "expected end of" in combinedLower ||
            "unexpected end" in combinedLower ||
            "json input: {" in combinedLower
    }

    private fun suffix(detail: String): String =
        if (detail.isBlank()) "" else ": $detail"
}
