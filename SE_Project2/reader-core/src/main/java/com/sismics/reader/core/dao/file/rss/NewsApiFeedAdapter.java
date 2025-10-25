package com.sismics.reader.core.dao.file.rss;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.io.InputStream;
import java.net.URL;

import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONObject;

import com.sismics.reader.core.model.jpa.Article;
import com.sismics.reader.core.model.jpa.Feed;

public class NewsApiFeedAdapter implements AdapterFeedReader{
    @Override
    public FeedResult getFeed(String url) throws Exception {
        // fetching data from NewsAPI
        String jsonResponse = fetchNewsApiData(url);
        JSONObject jsonObject = new JSONObject(jsonResponse);

        int feed_id = 1;

        // Parse the feed title from NewsAPI response
        Feed feed = new Feed();
        feed.setTitle("NewsAPI Feed");
        feed.setUrl(url);
        feed.setDescription("NewsAPI Feed Description");
        feed.setCreateDate(Date.from(new Date().toInstant()));
        feed.setBaseUri(url);
        feed.setLanguage("en");
        feed.setId(feed_id + "");
        feed.setLastFetchDate(Date.from(new Date().toInstant()));
        feed.setRssUrl(url);

        // Parse the articles from JSON response
        List<Article> articles = new ArrayList<>();
        JSONArray articlesArray = jsonObject.getJSONArray("articles");

        for (int i = 0; i < articlesArray.length(); i++) {
            JSONObject obj = articlesArray.getJSONObject(i);
            Article article = new Article();
            article.setTitle(obj.optString("title"));
            article.setId(i + "");
            article.setUrl(obj.optString("url"));
            article.setDescription(obj.optString("description"));
            article.setGuid(i + "");
            article.setFeedId(feed_id + "");
            article.setCreateDate(Date.from(new Date().toInstant()));
            article.setCreator(obj.optString("author"));
            article.setBaseUri(obj.optString("url"));
            article.setCommentUrl("https://www.google.com");
            article.setCommentCount(0);
            article.setEnclosureUrl("https://www.google.com");
            article.setEnclosureType("image/jpeg");
            article.setEnclosureLength(100);
            articles.add(article);
        }

        // Return both Feed and Article List
        return new FeedResult(feed, articles);
    }

    private String fetchNewsApiData(String url) throws Exception {
        URL apiUrl = new URL(url);
        HttpURLConnection conn = (HttpURLConnection) apiUrl.openConnection();
        conn.setRequestMethod("GET");
        try (InputStream is = conn.getInputStream()) {
            return convertStreamToString(is);
        }
    }

    private String convertStreamToString(InputStream is) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        return sb.toString();
    }
}
