package com.indianservers.parentbustracker.domain.usecase

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class SettingsValidationResult(
    val isValid: Boolean,
    val message: String? = null,
)

class ValidateSettingsUseCase {
    operator fun invoke(apiBaseUrl: String, selectedBusId: String): SettingsValidationResult {
        val trimmedUrl = apiBaseUrl.trim()
        val trimmedBusId = selectedBusId.trim()

        return when {
            trimmedUrl.isEmpty() -> SettingsValidationResult(
                isValid = false,
                message = "API base URL is required.",
            )

            !trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://") ->
                SettingsValidationResult(
                    isValid = false,
                    message = "API base URL must start with http:// or https://.",
                )

            trimmedUrl.toHttpUrlOrNull() == null -> SettingsValidationResult(
                isValid = false,
                message = "Enter a valid API base URL.",
            )

            trimmedBusId.isEmpty() -> SettingsValidationResult(
                isValid = false,
                message = "Selected Bus ID is required.",
            )

            "/" in trimmedBusId || "?" in trimmedBusId || "#" in trimmedBusId ->
                SettingsValidationResult(
                    isValid = false,
                    message = "Selected Bus ID must not contain URL path characters.",
                )

            else -> SettingsValidationResult(isValid = true)
        }
    }
}
