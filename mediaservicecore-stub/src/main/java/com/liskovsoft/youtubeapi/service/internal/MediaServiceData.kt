package com.liskovsoft.youtubeapi.service.internal

class MediaServiceData private constructor() {
    fun setFormatEnabled(format: Int, enabled: Boolean) {}
    fun isFormatEnabled(format: Int): Boolean = false
    fun setPreferredPlayerClient(client: Any?) {}
    companion object {
        const val FORMATS_EXTENDED_HLS = 1
        private val inst = MediaServiceData()
        @JvmStatic fun instance(): MediaServiceData = inst
    }
}

class FormatInfoWrapper(val wrapped: Any? = null) {
    companion object {
        @JvmStatic fun invalidateCache() {}
    }
}
