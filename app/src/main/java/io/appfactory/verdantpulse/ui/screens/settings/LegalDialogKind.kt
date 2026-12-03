package io.appfactory.verdantpulse.ui.screens.settings

import androidx.annotation.StringRes
import io.appfactory.verdantpulse.R

enum class LegalDialogKind(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY_POLICY -> R.string.legal_privacy_title
                TERMS_OF_SERVICE -> R.string.legal_terms_title
                OPEN_SOURCE_LICENSES -> R.string.legal_licenses_title
            }
}
