package com.sismics.reader.rest.resource;

import com.sismics.reader.core.dao.jpa.FeedDao;
import com.sismics.reader.core.dao.jpa.FeedSubscriptionDao;
import com.sismics.reader.core.dao.jpa.criteria.FeedCriteria;
import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.dto.FeedDto;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;

import org.codehaus.jettison.json.JSONException;
import java.util.List;

public class FindFeedCommand implements Command<FeedDto> {
    private String fromUserName;
    private String feedTitle;

    public FindFeedCommand(String fromUserName, String feedTitle) {
        this.fromUserName = fromUserName;
        this.feedTitle = feedTitle;
    }

    @Override
    public FeedDto execute() throws JSONException {
        FeedSubscriptionCriteria criteria = new FeedSubscriptionCriteria()
            .setFeedUrl("localhost:8080/" + fromUserName + "/" + feedTitle);
        FeedSubscriptionDao dao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> subscriptions = dao.findByCriteria(criteria);

        if (subscriptions.isEmpty()) {
            throw new RuntimeException("Feed not found");
        }

        FeedCriteria feedCriteria = new FeedCriteria().setFeedUrl(subscriptions.get(0).getFeedUrl());
        FeedDao feedDao = new FeedDao();
        List<FeedDto> feeds = feedDao.findByCriteria(feedCriteria);

        if (feeds.isEmpty()) {
            throw new RuntimeException("Feed URL not found");
        }

        return feeds.get(0);
    }
}
