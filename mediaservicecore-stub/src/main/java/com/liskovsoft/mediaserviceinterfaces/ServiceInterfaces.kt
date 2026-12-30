package com.liskovsoft.mediaserviceinterfaces

import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.mediaserviceinterfaces.data.DeArrowData
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemStoryboard
import com.liskovsoft.mediaserviceinterfaces.data.NotificationState
import com.liskovsoft.mediaserviceinterfaces.data.PlaylistInfo
import com.liskovsoft.mediaserviceinterfaces.data.SponsorSegment
import com.liskovsoft.mediaserviceinterfaces.oauth.Account
import io.reactivex.Observable

interface ServiceManager {
    val contentService: ContentService
    val mediaItemService: MediaItemService
    val signInService: SignInService
    val commentsService: CommentsService
    val liveChatService: LiveChatService
    fun invalidateCache() {}
    fun refreshCacheIfNeeded() {}
    fun warmUpCacheIfNeeded() {}
    fun resetPlaybackClient() {}
    fun switchNextClientNow() {}
    fun invalidateFormatCache(videoId: String? = null) {}
}

interface LiveChatService {
    fun openLiveChatObserve(chatKey: String?): Observable<ChatItem> = Observable.empty()
}

interface ChatItem {
    val id: String? get() = null
    val authorName: String? get() = null
    val message: String? get() = null
}

interface ContentService {
    val homeObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val subscriptionsObserve: Observable<MediaGroup> get() = Observable.empty()
    val subscribedChannelsByNameObserve: Observable<MediaGroup> get() = Observable.empty()
    val historyObserve: Observable<MediaGroup> get() = Observable.empty()
    val shortsObserve: Observable<MediaGroup> get() = Observable.empty()
    val musicObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val newsObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val gamingObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val sportsObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val liveObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val playlistsObserve: Observable<MediaGroup> get() = Observable.empty()
    val moviesObserve: Observable<MediaGroup> get() = Observable.empty()
    val recommendedObserve: Observable<MediaGroup> get() = Observable.empty()
    val trendingObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val subscribedChannelsObserve: Observable<MediaGroup> get() = Observable.empty()
    val subscribedChannelsByNewContentObserve: Observable<MediaGroup> get() = Observable.empty()
    val playlistRowsObserve: Observable<List<MediaGroup>> get() = Observable.just(emptyList())
    val notificationsObserve: Observable<MediaGroup> get() = Observable.empty()

    fun getSubscriptionsObserve(type: Int): Observable<MediaGroup> = Observable.empty()
    fun getMusicObserve(type: Int): Observable<List<MediaGroup>> = Observable.just(emptyList())
    fun getPlaylist(id: String?): MediaGroup? = null
    fun getChannelObserve(channelId: String?): Observable<List<MediaGroup>> = Observable.just(emptyList())
    fun getChannelObserve(item: MediaItem?): Observable<List<MediaGroup>> = Observable.just(emptyList())
    fun getChannelSortingObserve(channelId: String?): Observable<List<MediaGroup>> = Observable.just(emptyList())
    fun getChannelSortingObserve(item: MediaItem?): Observable<List<MediaGroup>> = Observable.just(emptyList())
    fun getSearchObserve(searchText: String?): Observable<List<MediaGroup>> = Observable.just(emptyList())
    fun getSearchObserve(searchText: String?, options: Int): Observable<List<MediaGroup>> = Observable.just(emptyList())
    fun getSearchTagsObserve(searchText: String?): Observable<List<String>> = Observable.just(emptyList())
    fun continueGroup(mediaGroup: MediaGroup?): MediaGroup? = null
    fun continueGroupObserve(mediaGroup: MediaGroup?): Observable<MediaGroup> = Observable.empty()
    fun getGroup(item: MediaItem?): MediaGroup? = null
    fun getGroup(reloadPageKey: String?): MediaGroup? = null
    fun getGroupObserve(item: MediaItem?): Observable<MediaGroup> = Observable.empty()
    fun getGroupObserve(reloadPageKey: String?): Observable<MediaGroup> = Observable.empty()
    fun getPinnedChannels(): Observable<MediaGroup> = Observable.empty()
    fun getChannelTab(channelId: String?, params: String?): MediaGroup? = null
    fun clearSearchHistory() {}
    fun removeSearchTag(tag: String?) {}
}

interface MediaItemService {
    fun getFormatInfoObserve(videoId: String?): Observable<MediaItemFormatInfo> = Observable.empty()
    fun getFormatInfoObserve(item: MediaItem?): Observable<MediaItemFormatInfo> = Observable.empty()
    fun getFormatInfo(videoId: String?): MediaItemFormatInfo? = null
    fun getFormatInfo(item: MediaItem?): MediaItemFormatInfo? = null
    fun getMetadataObserve(videoId: String?): Observable<MediaItemMetadata> = Observable.empty()
    fun getMetadataObserve(item: MediaItem?): Observable<MediaItemMetadata> = Observable.empty()
    fun getMetadata(videoId: String?): MediaItemMetadata? = null
    fun getMetadata(item: MediaItem?): MediaItemMetadata? = null
    fun getStoryboardObserve(videoId: String?): Observable<MediaItemStoryboard> = Observable.empty()
    fun getSponsorSegments(videoId: String?): List<SponsorSegment> = emptyList()
    fun getSponsorSegments(videoId: String?, categories: Set<String>?): List<SponsorSegment> = emptyList()
    fun getSponsorSegmentsObserve(videoId: String?): Observable<List<SponsorSegment>> = Observable.just(emptyList())
    fun getSponsorSegmentsObserve(videoId: String?, categories: Set<String>?): Observable<List<SponsorSegment>> = Observable.just(emptyList())
    fun getDeArrowDataObserve(videoIds: List<String>?): Observable<DeArrowData> = Observable.empty()
    fun getPlaylistsInfoObserve(videoId: String?): Observable<List<PlaylistInfo>> = Observable.just(emptyList())
    fun updateHistoryPosition(videoId: String?, positionSec: Float) {}
    fun updateHistoryPosition(item: MediaItem?, positionSec: Float) {}
    fun updateHistoryPositionObserve(videoId: String?, positionSec: Float): Observable<Void> = Observable.empty()
    fun updateHistoryPositionObserve(item: MediaItem?, positionSec: Float): Observable<Void> = Observable.empty()
    fun hideNotificationObserve(item: MediaItem?): Observable<Void> = Observable.empty()
    fun setLikeObserve(videoId: String?): Observable<Void> = Observable.empty()
    fun setLikeObserve(item: MediaItem?): Observable<Void> = Observable.empty()
    fun removeLikeObserve(videoId: String?): Observable<Void> = Observable.empty()
    fun removeLikeObserve(item: MediaItem?): Observable<Void> = Observable.empty()
    fun setDislikeObserve(videoId: String?): Observable<Void> = Observable.empty()
    fun setDislikeObserve(item: MediaItem?): Observable<Void> = Observable.empty()
    fun removeDislikeObserve(videoId: String?): Observable<Void> = Observable.empty()
    fun removeDislikeObserve(item: MediaItem?): Observable<Void> = Observable.empty()
    fun subscribeObserve(channelId: String?): Observable<Void> = Observable.empty()
    fun unsubscribeObserve(channelId: String?): Observable<Void> = Observable.empty()
    fun markAsNotInterestedObserve(item: MediaItem?): Observable<Void> = Observable.empty()
    fun markAsNotInterestedObserve(token: String?): Observable<Void> = Observable.empty()
    fun addToPlaylistObserve(playlistId: String?, videoId: String?): Observable<Void> = Observable.empty()
    fun removeFromPlaylistObserve(playlistId: String?, videoId: String?): Observable<Void> = Observable.empty()
    fun createPlaylistObserve(playlistName: String?, videoId: String?): Observable<Void> = Observable.empty()
    fun removePlaylistObserve(playlistId: String?): Observable<Void> = Observable.empty()
    fun renamePlaylistObserve(playlistId: String?, playlistName: String?): Observable<Void> = Observable.empty()
    fun setNotificationStateObserve(state: NotificationState?): Observable<Void> = Observable.empty()
}

interface CommentsService {
    fun getCommentsObserve(key: String?): Observable<CommentGroup> = Observable.empty()
    fun toggleLikeObserve(key: String?): Observable<Void> = Observable.empty()
}

interface SignInService {
    val accounts: List<Account> get() = emptyList()
    val selectedAccount: Account? get() = null
    val isSigned: Boolean get() = false
    fun selectAccount(account: Account?) {}
    fun removeAccount(account: Account?) {}
    fun signInObserve(): Observable<String> = Observable.empty()
    fun signOut() {}
    fun checkAuth(): Boolean = false
    fun refreshAccounts() {}
    fun addOnAccountChange(listener: OnAccountChange?) {}
    fun removeOnAccountChange(listener: OnAccountChange?) {}

    interface OnAccountChange {
        fun onAccountChanged(account: Account?)
    }
}
