package com.sismics.reader.rest.resource;

import com.sismics.reader.core.model.context.AppContext;
import com.sismics.reader.core.model.jpa.FeedSubscription;
import com.sismics.reader.core.service.FeedService;
import com.sismics.reader.core.util.EntityManagerUtil;

import com.sismics.security.IPrincipal;


import org.codehaus.jettison.json.JSONException;

public class InitializeUserArticlesCommand implements Command<Void> {
    private FeedSubscription subscription;
    private IPrincipal principal;

    public InitializeUserArticlesCommand(FeedSubscription subscription, IPrincipal principal) {
        this.subscription = subscription;
        this.principal = principal;
    }

    @Override
    public Void execute() throws JSONException {
        FeedService feedService = AppContext.getInstance().getFeedService();
        EntityManagerUtil.flush();
        feedService.createInitialUserArticle(principal.getId(), subscription);
        return null;
    }
}

