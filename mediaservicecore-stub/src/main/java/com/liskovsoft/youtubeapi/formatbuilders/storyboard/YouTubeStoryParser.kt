package com.liskovsoft.youtubeapi.formatbuilders.storyboard

import com.liskovsoft.mediaserviceinterfaces.data.MediaItemStoryboard

class YouTubeStoryParser private constructor() {
    fun setSegmentDurationUs(value: Long) {}
    fun setStartSegmentNum(value: Int) {}
    fun extractStory(): MediaItemStoryboard? = null
    companion object {
        @JvmStatic fun from(spec: String?): YouTubeStoryParser = YouTubeStoryParser()
    }
}
