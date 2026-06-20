package com.indianservers.parentbustracker.domain.usecase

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

            trimmedBusId.isEmpty() -> SettingsValidationResult(
                isValid = false,
                message = "Selected Bus ID is required.",
            )

            else -> SettingsValidationResult(isValid = true)
        }
    }
}
