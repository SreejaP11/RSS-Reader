package com.sismics.reader.rest.resource;

import com.sismics.reader.core.dao.jpa.CategoryDao;
import com.sismics.reader.core.dao.jpa.FeedSubscriptionDao;
import com.sismics.reader.core.dao.jpa.dto.FeedDto;
import com.sismics.reader.core.model.jpa.Category;
import com.sismics.reader.core.model.jpa.FeedSubscription;

import com.sismics.security.IPrincipal;

import org.codehaus.jettison.json.JSONException;

public class CreateSubscriptionCommand implements Command<FeedSubscription> {
    private FeedDto foundFeed;
    private com.sismics.security.IPrincipal principal;
    private String feed_title;


    public CreateSubscriptionCommand(FeedDto foundFeed, IPrincipal principal, String feed_title) {
        this.foundFeed = foundFeed;
        this.principal = principal;
        this.feed_title = feed_title;
    }

    @Override
    public FeedSubscription execute() throws JSONException {
        FeedSubscriptionDao dao = new FeedSubscriptionDao();
        CategoryDao categoryDao = new CategoryDao();
        Category category = categoryDao.getRootCategory(principal.getId());
        Integer displayOrder = dao.getCategoryCount(category.getId(), principal.getId());

        FeedSubscription subscription = new FeedSubscription();
        subscription.setUserId(principal.getId());
        subscription.setFeedId(foundFeed.getId());
        subscription.setCategoryId(category.getId());
        subscription.setOrder(displayOrder);
        subscription.setUnreadCount(0);
        subscription.setTitle("[S] " + feed_title);

        dao.create(subscription);
        return subscription;
    }
}

