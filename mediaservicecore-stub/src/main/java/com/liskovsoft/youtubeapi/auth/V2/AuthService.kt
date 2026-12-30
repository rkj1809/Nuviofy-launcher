package com.liskovsoft.youtubeapi.auth.V2

class AuthService private constructor() {
    fun checkNow() {}
    companion object {
        private val inst = AuthService()
        @JvmStatic fun instance(): AuthService = inst
    }
}
