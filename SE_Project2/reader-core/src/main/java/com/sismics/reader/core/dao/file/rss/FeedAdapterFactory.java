package com.sismics.reader.core.dao.file.rss;

import com.sismics.reader.core.service.FeedService;

public class FeedAdapterFactory {
    private final FeedService feedService;

    public FeedAdapterFactory(FeedService feedService) {
        this.feedService = feedService;
    }

    public AdapterFeedReader getAdapter(String url) {
        if (url.contains("newsapi.org")) {
            return new NewsApiFeedAdapter();
        } else {
            return new RssFeedAdapter(feedService);
        }
    }
}
