package com.sismics.reader.rest.resource;

import com.sismics.reader.core.model.jpa.Article;

import java.util.Date;


public class ArticleBuilder {
    private final Article article = new Article();
    
    public ArticleBuilder setId(String id) { article.setId(id); return this; }
    public ArticleBuilder setTitle(String title) { article.setTitle(title); return this; }
    public ArticleBuilder setDescription(String description) { article.setDescription(description); return this; }
    public ArticleBuilder setUrl(String url) { article.setUrl(url); return this; }
    public ArticleBuilder setPublicationDate(Date date) { article.setPublicationDate(date); return this; }
    public ArticleBuilder setCreator(String creator) { article.setCreator(creator); return this; }
    public ArticleBuilder setFeedId(String feedId) { article.setFeedId(feedId); return this; }
    public ArticleBuilder setGuid(String guid) { article.setGuid(guid); return this; }
    public Article build() { return article; }
}