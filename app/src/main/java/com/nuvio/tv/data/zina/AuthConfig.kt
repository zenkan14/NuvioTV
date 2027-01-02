package com.nuvio.tv.data.zina

import com.nuvio.tv.BuildConfig

/**
 * Static Zina authentication values compiled into this build.
 *
 * Authorized values must be supplied by the build environment and must not be generated,
 * derived from MAC/time data, or replaced at runtime by the credential settings UI.
 */
internal object AuthConfig {
    val STATIC_KEY: String = configuredBuildValue(BuildConfig.ZINA_API_KEY)
    val STATIC_HASH: String = configuredBuildValue(BuildConfig.ZINA_API_HASH)
    val STATIC_AUTH_TOKEN: String = configuredBuildValue(BuildConfig.ZINA_APP_AUTH_TOKEN)

    val isConfigured: Boolean
        get() = STATIC_KEY.isNotBlank() &&
            STATIC_HASH.isNotBlank() &&
            STATIC_AUTH_TOKEN.isNotBlank()

    private fun configuredBuildValue(value: String): String =
        value.trim().takeUnless { it.startsWith("PLACEHOLDER_", ignoreCase = true) }.orEmpty()
}
