package com.example.googlephotos.data.unlock

/**
 * Centralized Configuration for the Hidden Private Gallery Unlock Flow.
 *
 * Requirements:
 * 1. Navigate through innocuous screens:
 *    Account Modal -> Photos Settings -> About & Diagnostics -> Tap Build Version 5 Times.
 * 2. Secondary shortcut: Long-press the Google Photos Logo in the Top Search Bar for 3 seconds.
 * 3. Successful sequence prompts for the Master PIN.
 * 4. Correct PIN unlocks the Android System Photo Picker to import private photos.
 */
object UnlockConfig {
    /**
     * The master passcode required to access the photo import / authorization picker.
     * Easily changed here.
     */
    const val DEFAULT_PIN: String = "1998"

    /**
     * Number of consecutive taps required on the diagnostic build version label.
     */
    const val REQUIRED_TAP_COUNT: Int = 5

    /**
     * Max interval between taps in milliseconds.
     */
    const val TAP_INTERVAL_WINDOW_MS: Long = 1500L

    /**
     * Title displayed on the secret PIN prompt.
     */
    const val PIN_PROMPT_TITLE: String = "Security Verification"
    const val PIN_PROMPT_SUBTITLE: String = "Enter PIN to continue"
}
