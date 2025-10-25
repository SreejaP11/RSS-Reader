package com.sismics.reader.core.dao.file.rss;

import com.sismics.reader.core.model.jpa.Article;
import com.sismics.reader.core.model.jpa.Feed;
import com.sismics.reader.core.service.FeedService;
import java.util.List;

public class RssFeedAdapter implements AdapterFeedReader{
    private final FeedService feedService;

    public RssFeedAdapter(FeedService feedService) {
        this.feedService = feedService;
    }

    @Override
    public FeedResult getFeed(String url) throws Exception {
        // Reuse your existing code for parsing RSS feeds.
        RssReader rssReader = feedService.parseFeedOrPage(url, true);

        // Get both Feed and ArticleList
        Feed feed = rssReader.getFeed();
        List<Article> articles = rssReader.getArticleList();

        // Return both of them wrapped in FeedResult
        return new FeedResult(feed, articles);
    }
}
