package com.sismics.reader.rest.resource;

import com.sismics.reader.core.dao.jpa.CategoryDao;
import com.sismics.reader.core.dao.jpa.FeedSubscriptionDao;
import com.sismics.reader.core.dao.jpa.UserArticleDao;
import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.criteria.UserArticleCriteria;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import com.sismics.reader.core.dao.jpa.dto.UserArticleDto;
import com.sismics.reader.core.model.jpa.Category;
import com.sismics.reader.core.model.jpa.FeedSubscription;
import com.sismics.reader.core.util.jpa.PaginatedList;
import com.sismics.reader.core.util.jpa.PaginatedLists;
import com.sismics.reader.rest.assembler.ArticleAssembler;
import com.sismics.rest.exception.ClientException;
import com.sismics.rest.exception.ForbiddenClientException;
import com.sismics.rest.util.ValidationUtil;
import com.sismics.reader.core.model.CategoryComponent;
import com.sismics.reader.core.model.CategoryComposite;
import com.sismics.reader.core.model.SubscriptionLeaf;
import com.sismics.reader.core.model.CategoryTreeFactory;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;
import org.codehaus.jettison.json.JSONArray;

import javax.persistence.NoResultException;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;
import java.nio.charset.StandardCharsets;


/**
 * Category REST resources.
 * 
 * @author jtremeaux
 */
@Path("/category")
public class CategoryResource extends BaseResource {
    /**
     * Returns all categories.
     * 
     * @return Response
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response list() throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Get the root category
        CategoryDao categoryDao = new CategoryDao();
        Category rootCategory = categoryDao.getRootCategory(principal.getId());
        
        // Get all categories
        List<Category> allCategories = categoryDao.findByUserId(principal.getId());
        
        // Build category tree
        JSONObject rootCategoryJson = new JSONObject();
        rootCategoryJson.put("id", rootCategory.getId());
        rootCategoryJson.put("name", rootCategory.getName());
        rootCategoryJson.put("categories", buildCategoryTree(allCategories, rootCategory.getId()));
        
        // Build the response
        List<JSONObject> rootCategories = new ArrayList<JSONObject>();
        rootCategories.add(rootCategoryJson);
        
        JSONObject response = new JSONObject();
        response.put("categories", rootCategories);
        return Response.ok().entity(response).build();
    }
    
    /**
     * Recursively builds the category tree.
     * 
     * @param allCategories List of all categories
     * @param parentId Parent category ID
     * @return List of category JSON objects
     */
    private List<JSONObject> buildCategoryTree(List<Category> allCategories, String parentId) throws JSONException {
        List<JSONObject> children = new ArrayList<JSONObject>();
        
        for (Category category : allCategories) {
            if (parentId.equals(category.getParentId())) {
                JSONObject categoryJson = new JSONObject();
                categoryJson.put("id", category.getId());
                categoryJson.put("name", category.getName());
                categoryJson.put("categories", buildCategoryTree(allCategories, category.getId()));
                children.add(categoryJson);
            }
        }
        
        return children;
    }
    
    /**
     * Returns all articles in a category.
     * 
     * @param id Category ID
     * @param unread Returns only unread articles
     * @param limit Page limit
     * @param afterArticle Start the list after this article
     * @return Response
     */
    @GET
    @Path("{id: [a-z0-9\\-]+}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response get(
            @PathParam("id") String id,
            @QueryParam("unread") boolean unread,
            @QueryParam("limit") Integer limit,
            @QueryParam("after_article") String afterArticle) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Get the category
        CategoryDao categoryDao = new CategoryDao();
        Category category;
        try {
            category = categoryDao.getCategory(id, principal.getId());
        } catch (NoResultException e) {
            throw new ClientException("CategoryNotFound", MessageFormat.format("Category not found: {0}", id));
        }

        // Get the articles
        UserArticleDao userArticleDao = new UserArticleDao();
        UserArticleCriteria userArticleCriteria = new UserArticleCriteria()
                .setUnread(unread)
                .setUserId(principal.getId())
                .setSubscribed(true)
                .setVisible(true);
        if (category.getParentId() != null) {
            userArticleCriteria.setCategoryId(id);
        }
        if (afterArticle != null) {
            // Paginate after this user article
            UserArticleCriteria afterArticleCriteria = new UserArticleCriteria()
                    .setUserArticleId(afterArticle)
                    .setUserId(principal.getId());
            List<UserArticleDto> userArticleDtoList = userArticleDao.findByCriteria(afterArticleCriteria);
            if (userArticleDtoList.isEmpty()) {
                throw new ClientException("ArticleNotFound", MessageFormat.format("Can't find user article {0}", afterArticle));
            }
            UserArticleDto userArticleDto = userArticleDtoList.iterator().next();

            userArticleCriteria.setArticlePublicationDateMax(new Date(userArticleDto.getArticlePublicationTimestamp()));
            userArticleCriteria.setArticleIdMax(userArticleDto.getArticleId());
        }

        PaginatedList<UserArticleDto> paginatedList = PaginatedLists.create(limit, null);
        userArticleDao.findByCriteria(paginatedList, userArticleCriteria, null, null);
        
        // Build the response
        JSONObject response = new JSONObject();

        List<JSONObject> articles = new ArrayList<JSONObject>();
        for (UserArticleDto userArticle : paginatedList.getResultList()) {
            articles.add(ArticleAssembler.asJson(userArticle));
        }
        response.put("articles", articles);

        return Response.ok().entity(response).build();
    }
    
    /**
     * Creates a new category.
     * 
     * @param name Category name
     * @param parentId Parent category ID (optional, if null then root category is parent)
     * @return Response
     */
    @PUT
    @Produces(MediaType.APPLICATION_JSON)
    public Response add(
            @FormParam("name") String name,
            @FormParam("parent_id") String parentId) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Validate input data
        name = ValidationUtil.validateLength(name, "name", 1, 100, false);
        
        // Get the parent category
        CategoryDao categoryDao = new CategoryDao();
        Category parentCategory;
        if (parentId == null || parentId.trim().isEmpty()) {
            // If no parent specified, use root category
            parentCategory = categoryDao.getRootCategory(principal.getId());
        } else {
            try {
                parentCategory = categoryDao.getCategory(parentId, principal.getId());
            } catch (NoResultException e) {
                throw new ClientException("CategoryNotFound", MessageFormat.format("Parent category not found: {0}", parentId));
            }
        }
        
        // Get the display order
        int displayOrder = categoryDao.getCategoryCount(parentCategory.getId(), principal.getId());
        
        // Create the category
        Category category = new Category();
        category.setUserId(principal.getId());
        category.setParentId(parentCategory.getId());
        category.setName(name);
        category.setOrder(displayOrder);
        String categoryId = categoryDao.create(category);
        
        JSONObject response = new JSONObject();
        response.put("id", categoryId);
        return Response.ok().entity(response).build();
    }

    /**
     * Deletes a category.
     * 
     * @param id Category ID
     * @return Response
     */
    @DELETE
    @Path("{id: [a-z0-9\\-]+}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response delete(
            @PathParam("id") String id) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        // Get the category
        CategoryDao categoryDao = new CategoryDao();
        try {
            categoryDao.getCategory(id, principal.getId());
        } catch (NoResultException e) {
            throw new ClientException("CategoryNotFound", MessageFormat.format("Category not found: {0}", id));
        }
        
        // Move subscriptions in this category to root
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscription> feedSubscriptionList = feedSubscriptionDao.findByCategory(id);
        Category rootCategory = categoryDao.getRootCategory(principal.getId());
        for (FeedSubscription feedSubscription : feedSubscriptionList) {
            feedSubscription.setCategoryId(rootCategory.getId());
            feedSubscriptionDao.update(feedSubscription);
            feedSubscriptionDao.reorder(feedSubscription, 0);
        }
        
        // Delete the category
        categoryDao.delete(id);
        
        // Always return ok
        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }

    /**
     * Marks all articles in this category as read.
     * 
     * @param id Category ID
     * @return Response
     */
    @POST
    @Path("{id: [a-z0-9\\-]+}/read")
    @Produces(MediaType.APPLICATION_JSON)
    public Response read(
            @PathParam("id") String id) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Get the category
        Category category;
        try {
            category = new CategoryDao().getCategory(id, principal.getId());
        } catch (NoResultException e) {
            throw new ClientException("CategoryNotFound", MessageFormat.format("Category not found: {0}", id));
        }

        // Marks all articles as read in this category
        UserArticleDao userArticleDao = new UserArticleDao();
        userArticleDao.markAsRead(new UserArticleCriteria()
                .setUserId(principal.getId())
                .setSubscribed(true)
                .setCategoryId(id));

        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        for (FeedSubscriptionDto feedSubscrition : feedSubscriptionDao.findByCriteria(new FeedSubscriptionCriteria()
                .setCategoryId(category.getId())
                .setUserId(principal.getId()))) {
            feedSubscriptionDao.updateUnreadCount(feedSubscrition.getId(), 0);
        }
        
        // Always return ok
        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }

    /**
     * Updates the category.
     * 
     * @param id Category ID
     * @param name Category name
     * @param order Display order of this category
     * @param folded True if this category is folded in the subscriptions tree.
     * @return Response
     */
    @POST
    @Path("{id: [a-z0-9\\-]+}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response update(
            @PathParam("id") String id,
            @FormParam("name") String name,
            @FormParam("order") Integer order,
            @FormParam("folded") Boolean folded) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Validate input data
        name = ValidationUtil.validateLength(name, "name", 1, 100, true);
        
        // Get the category
        CategoryDao categoryDao = new CategoryDao();
        Category category;
        try {
            category = categoryDao.getCategory(id, principal.getId());
        } catch (NoResultException e) {
            throw new ClientException("CategoryNotFound", MessageFormat.format("Category not found: {0}", id));
        }
        
        // Update the category
        if (name != null) {
            category.setName(name);
        }
        if (folded != null) {
            category.setFolded(folded);
        }
        categoryDao.update(category);
        
        // Reorder categories
        if (order != null) {
            categoryDao.reorder(category, order);
        }
        
        // Always return ok
        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }

    @POST
    @Path("/summarize")
    @Produces(MediaType.APPLICATION_JSON)
    public Response summarize() throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        // Get all categories
        CategoryDao categoryDao = new CategoryDao();
        List<Category> allCategories = categoryDao.findByUserId(principal.getId());
        
        // Get articles for each category
        UserArticleDao userArticleDao = new UserArticleDao();
        JSONObject response = new JSONObject();
        JSONArray categorySummaries = new JSONArray();

        for (Category category : allCategories) {
            // Get articles for this category
            UserArticleCriteria userArticleCriteria = new UserArticleCriteria()
                    .setUserId(principal.getId())
                    .setSubscribed(true)
                    .setVisible(true)
                    .setCategoryId(category.getId());
            
            List<UserArticleDto> articles = userArticleDao.findByCriteria(userArticleCriteria);
            
            if (!articles.isEmpty()) {
                // Prepare content for Gemini API
                StringBuilder content = new StringBuilder();
                content.append("Category: ").append(category.getName()).append("\n\n");
                content.append("Articles:\n");
                
                // Take up to 5 most recent articles
                int count = 0;
                for (UserArticleDto article : articles) {
                    if (count >= 15) break;
                    content.append("- ").append(article.getArticleTitle()).append("\n");
                    if (article.getArticleDescription() != null) {
                        content.append(article.getArticleDescription()).append("\n");
                    }
                    content.append("\n");
                    count++;
                }

                // Call Gemini API
                try {
                    String summary = callGeminiAPI(content.toString());
                    
                    JSONObject categorySummary = new JSONObject();
                    categorySummary.put("categoryId", category.getId());
                    categorySummary.put("categoryName", category.getName());
                    categorySummary.put("summary", summary);
                    categorySummaries.put(categorySummary);
                } catch (Exception e) {
                    // Log error but continue with other categories
                    e.printStackTrace();
                }
            }
        }

        response.put("summaries", categorySummaries);
        return Response.ok().entity(response).build();
    }

    private String callGeminiAPI(String content) throws IOException, JSONException {
        String apiKey = "AIzaSyDxiGvSlgcwCHmJ_RWLBcF9H2lkRL8EoJc";
        String apiUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + apiKey;

        JSONObject requestBody = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject contentObj = new JSONObject();
        JSONArray parts = new JSONArray();
        JSONObject text = new JSONObject();
        text.put("text", "Please provide a concise summary of the following articles from this category:\n\n" + content);
        parts.put(text);
        contentObj.put("parts", parts);
        contents.put(contentObj);
        requestBody.put("contents", contents);

        URL url = new URL(apiUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        conn.getOutputStream().write(requestBody.toString().getBytes(StandardCharsets.UTF_8));

        Scanner scanner = new Scanner(conn.getInputStream());
        StringBuilder response = new StringBuilder();
        while (scanner.hasNext()) {
            response.append(scanner.nextLine());
        }
        scanner.close();

        JSONObject jsonResponse = new JSONObject(response.toString());
        return jsonResponse.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text");
    }
}
