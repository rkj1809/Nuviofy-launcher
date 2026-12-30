package com.liskovsoft.youtubeapi.community

data class ChannelTab(
    val title: String = "",
    val params: String = "",
    val kind: Kind = Kind.VIDEOS
) {
    enum class Kind { VIDEOS, SHORTS, LIVE, PLAYLISTS, POSTS }
}

data class ChannelPost(
    val id: String = "",
    val author: String = "",
    val avatar: String? = null,
    val published: String? = null,
    val text: String = "",
    val picture: String? = null,
    val image: String? = null,
    val likes: String? = null,
    val comments: String? = null,
    val commentsKey: String? = null
)

data class ChannelAbout(
    val avatar: String? = null,
    val banner: String? = null,
    val handle: String? = null,
    val subscribers: String? = null,
    val description: String? = null,
    val facts: List<String> = emptyList(),
    val links: String? = null,
    val verified: Boolean = false,
    val tabs: List<ChannelTab> = emptyList()
)

object YouTubeCommunity {
    fun about(channelId: String): ChannelAbout? = null
    fun posts(channelId: String, params: String): List<ChannelPost> = emptyList()
    fun dislike(key: String, on: Boolean): Boolean = false
    fun comment(videoId: String, text: String): Boolean = false
    fun reply(videoId: String, parentId: String, text: String): Boolean = false
}
