package com.sismics.reader.core.dao.file.rss;

public interface AdapterFeedReader {
    FeedResult getFeed(String url) throws Exception;
}
