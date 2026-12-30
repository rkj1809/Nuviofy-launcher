package com.liskovsoft.youtubeapi.service.data

import com.liskovsoft.mediaserviceinterfaces.data.MediaItem
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemStoryboard

open class YouTubeMediaItem(
    override val videoId: String? = null,
    override val channelId: String? = null
) : MediaItem {
    override val title: String? = null

    companion object {
        @JvmStatic fun fromIds(videoId: String?, channelId: String?): YouTubeMediaItem =
            YouTubeMediaItem(videoId, channelId)
    }
}

open class YouTubeMediaItemStoryboard : MediaItemStoryboard {
    companion object {
        @JvmStatic fun from(story: Any?): YouTubeMediaItemStoryboard = YouTubeMediaItemStoryboard()
    }
}
