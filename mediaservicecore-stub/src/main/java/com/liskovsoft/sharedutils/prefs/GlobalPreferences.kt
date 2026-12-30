package com.liskovsoft.sharedutils.prefs

import android.content.Context

class GlobalPreferences private constructor() {
    var mediaServiceAccountData: String = ""
    var preferredLanguage: String? = null
    var preferredCountry: String? = null

    companion object {
        private val inst = GlobalPreferences()
        @JvmStatic fun instance(context: Context?): GlobalPreferences = inst
        @JvmStatic fun sInstance(): GlobalPreferences = inst
    }
}
