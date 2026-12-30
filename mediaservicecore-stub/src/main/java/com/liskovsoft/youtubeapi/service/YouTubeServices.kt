package com.liskovsoft.youtubeapi.service

import com.liskovsoft.mediaserviceinterfaces.CommentsService
import com.liskovsoft.mediaserviceinterfaces.ContentService
import com.liskovsoft.mediaserviceinterfaces.LiveChatService
import com.liskovsoft.mediaserviceinterfaces.MediaItemService
import com.liskovsoft.mediaserviceinterfaces.ServiceManager
import com.liskovsoft.mediaserviceinterfaces.SignInService
import com.liskovsoft.mediaserviceinterfaces.oauth.Account

class YouTubeSignInService : SignInService {
    var accountsBlob: String? = null
    fun loadAccountsFromBlob(blob: String?) {}
    fun saveAccountsToBlob(): String? = null
    fun exportAccounts(): String = ""
    fun importAccounts(blob: String?) {}
    fun setAccounts(accounts: List<Account>) {}
    fun invalidateCache() {}
    fun printDebugInfo(): String = ""
    companion object {
        private val inst = YouTubeSignInService()
        @JvmStatic fun instance(): YouTubeSignInService = inst
    }
}

class YouTubeServiceManager private constructor() : ServiceManager {
    private val content = object : ContentService {}
    private val media = object : MediaItemService {}
    private val comments = object : CommentsService {}
    private val liveChat = object : LiveChatService {}
    private val signIn = YouTubeSignInService.instance()

    override val contentService: ContentService get() = content
    override val mediaItemService: MediaItemService get() = media
    override val signInService: SignInService get() = signIn
    override val commentsService: CommentsService get() = comments
    override val liveChatService: LiveChatService get() = liveChat

    companion object {
        private val inst = YouTubeServiceManager()
        @JvmStatic fun instance(): YouTubeServiceManager = inst
    }
}
