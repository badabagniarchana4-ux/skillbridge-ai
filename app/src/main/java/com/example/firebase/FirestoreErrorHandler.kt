package com.example.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            if (BuildConfig.DEBUG) {
                put("email", provider.email)
            }
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        if (BuildConfig.DEBUG) {
            put("email", currentUser?.email)
        }
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun formatFirestoreErrorMessage(exception: Throwable, fallback: String): String {
    val root = generateSequence(exception) { it.cause }
        .firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
        ?: return exception.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback

    return when (root.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Firestore denied permission. Verify you are signed in with Google and Firestore rules are deployed."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Your Google sign-in session expired. Please sign in again to sync to Cloud Firestore."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud Firestore is temporarily unreachable. Check your internet connection."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "Cloud Firestore timed out while syncing. Your local progress is still visible."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Cloud Firestore quota was temporarily reached. Please try syncing again later."
        else -> root.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
    }
}

