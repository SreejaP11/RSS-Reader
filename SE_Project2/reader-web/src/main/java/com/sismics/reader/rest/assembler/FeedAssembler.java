package com.sismics.reader.rest.assembler;

import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;

/**
 * Assembler for converting feed data to JSON.
 */
public class FeedAssembler {
    
    /**
     * Converts a FeedSubscriptionDto to a JSON object.
     * @param feed The feed subscription DTO
     * @return JSON object representing the feed
     * @throws JSONException if JSON conversion fails
     */
    public static JSONObject asJson(FeedSubscriptionDto feed) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("id", feed.getId());
        json.put("title", feed.getFeedSubscriptionTitle());
        json.put("url", feed.getFeedUrl());
        json.put("rss_url", feed.getFeedRssUrl());
        json.put("description", feed.getFeedDescription());
        json.put("category_id", feed.getCategoryId());
        json.put("category_name", feed.getCategoryName());
        json.put("unread_count", feed.getUnreadUserArticleCount());
        json.put("sync_fail_count", feed.getSynchronizationFailCount());
        json.put("create_date", feed.getCreateDate().getTime());
        return json;
    }
} 