package com.nuvio.tv.youtube;

import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import java.util.List;

/** Lightweight fork stub: SmartTube YouTube engine removed. */
public final class SubscriptionsPage {
    public static final class Channel {
        public final MediaItem item;
        public final String channelId;

        Channel(MediaItem item, String channelId) {
            this.item = item;
            this.channelId = channelId;
        }
    }

    public final List<MediaItem> relevant;
    public final String relevantTitle;
    public final List<MediaItem> shorts;
    public final List<Channel> topChannels;
    public final List<Channel> allChannels;

    private SubscriptionsPage(List<MediaItem> relevant, String relevantTitle, List<MediaItem> shorts,
                              List<Channel> topChannels, List<Channel> allChannels) {
        this.relevant = relevant;
        this.relevantTitle = relevantTitle;
        this.shorts = shorts;
        this.topChannels = topChannels;
        this.allChannels = allChannels;
    }

    public static SubscriptionsPage load() {
        return null;
    }
}
