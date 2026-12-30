package com.liskovsoft.youtubeapi.videoinfo.V2

import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.liskovsoft.youtubeapi.common.helpers.AppClient

class VideoInfoResult {
    var storyboardSpec: String? = null
    var segmentDurationUs: Long = 0L
    var startSegmentNum: Int = 0
}

class VideoInfoService private constructor() {
    fun getFormatInfo(videoId: String?): MediaItemFormatInfo? = null
    fun getVideoInfo(client: AppClient, videoId: String?, clickTrackingParams: String?): VideoInfoResult? = null
    companion object {
        private val inst = VideoInfoService()
        @JvmStatic fun instance(): VideoInfoService = inst
    }
}
