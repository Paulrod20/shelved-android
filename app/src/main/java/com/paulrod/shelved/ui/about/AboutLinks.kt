package com.paulrod.shelved.ui.about

import java.net.URLEncoder

// Swap for the business address before release; the privacy page lists the same one.
const val FeedbackEmail = "Pauldrodriguez20@gmail.com"
const val PrivacyPolicyUrl = "https://shelved-android.web.app/privacy"
const val IgdbUrl = "https://www.igdb.com"

/**
 * A mailto link with the subject and device details filled in, so bug reports arrive with the
 * version and phone already known.
 */
fun feedbackMailto(appVersion: String, androidVersion: String, device: String): String {
    val subject = "Shelved $appVersion feedback"
    val body = "\n\n---\nApp version: $appVersion\nAndroid: $androidVersion\nDevice: $device"
    return "mailto:$FeedbackEmail?subject=${encode(subject)}&body=${encode(body)}"
}

// URLEncoder is for HTML forms and writes spaces as "+", which mail apps show literally.
private fun encode(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
