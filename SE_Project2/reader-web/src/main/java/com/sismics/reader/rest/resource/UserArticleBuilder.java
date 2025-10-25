package com.sismics.reader.rest.resource;

import com.sismics.reader.core.model.jpa.UserArticle;

public class UserArticleBuilder {
    private final UserArticle userArticle = new UserArticle();
    
    public UserArticleBuilder setArticleId(String articleId) { userArticle.setArticleId(articleId); return this; }
    public UserArticleBuilder setUserId(String userId) { userArticle.setUserId(userId); return this; }
    public UserArticle build() { return userArticle; }
}
