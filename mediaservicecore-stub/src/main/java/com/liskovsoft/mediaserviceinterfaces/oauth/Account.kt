package com.liskovsoft.mediaserviceinterfaces.oauth

interface Account {
    val id: Int get() = 0
    val name: String? get() = null
    val email: String? get() = null
    val avatarImageUrl: String? get() = null
    val isSelected: Boolean get() = false
    val isEmpty: Boolean get() = true
    val isChannelName: Boolean get() = false
}
