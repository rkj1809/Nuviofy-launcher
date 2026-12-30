package com.liskovsoft.googlecommon.service.oauth

import com.liskovsoft.mediaserviceinterfaces.oauth.Account

data class YouTubeAccount(
    override val id: Int = 0,
    override val name: String? = null,
    override val email: String? = null,
    override val avatarImageUrl: String? = null,
    override val isSelected: Boolean = false,
    override val isEmpty: Boolean = true,
    override val isChannelName: Boolean = false,
    val pageIdToken: String? = null,
    val refreshToken: String? = null
) : Account
