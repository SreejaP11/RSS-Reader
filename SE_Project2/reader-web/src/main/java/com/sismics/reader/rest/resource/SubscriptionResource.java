package com.sismics.reader.rest.resource;

import com.google.common.base.Strings;
import com.google.common.io.ByteStreams;
import com.sismics.reader.core.dao.jpa.*;
import com.google.common.collect.Lists;
import com.sismics.reader.core.dao.jpa.criteria.ArticleCriteria;
import com.sismics.reader.core.dao.jpa.criteria.FeedCriteria;
import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.criteria.UserArticleCriteria;
import com.sismics.reader.core.dao.jpa.criteria.UserCriteria;
import com.sismics.reader.core.dao.jpa.dto.ArticleDto;
import com.sismics.reader.core.dao.jpa.dto.FeedDto;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import com.sismics.reader.core.dao.jpa.dto.UserArticleDto;
import com.sismics.reader.core.event.ArticleCreatedAsyncEvent;
import com.sismics.reader.core.event.FaviconUpdateRequestedEvent;
import com.sismics.reader.core.event.SubscriptionImportedEvent;
import com.sismics.reader.core.model.context.AppContext;
import com.sismics.reader.core.model.jpa.*;
import com.sismics.reader.core.service.FeedService;
import com.sismics.reader.core.util.DirectoryUtil;
import com.sismics.reader.core.util.EntityManagerUtil;
import com.sismics.reader.core.util.jpa.PaginatedList;
import com.sismics.reader.core.util.jpa.PaginatedLists;
import com.sismics.reader.core.util.sanitizer.ArticleSanitizer;
import com.sismics.reader.core.util.sanitizer.TextSanitizer;
import com.sismics.reader.rest.assembler.ArticleAssembler;
import com.sismics.reader.rest.constant.BaseFunction;
import com.sismics.rest.exception.ClientException;
import com.sismics.rest.exception.ForbiddenClientException;
import com.sismics.rest.exception.ServerException;
import com.sismics.rest.util.JsonUtil;
import com.sismics.rest.util.ValidationUtil;
import com.sismics.util.MessageUtil;
import com.sismics.util.UrlUtil;
import com.sun.jersey.multipart.FormDataBodyPart;
import com.sun.jersey.multipart.FormDataParam;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang.StringUtils;
import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;
import org.w3c.dom.DOMImplementation;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.persistence.NoResultException;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.ResponseBuilder;
import javax.ws.rs.core.StreamingOutput;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.dom.DOMSource;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.Principal;
import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Feed subscriptions REST resources.
 * 
 * @author jtremeaux
 */
@Path("/subscription")
public class SubscriptionResource extends BaseResource {
    /**
     * Returns the categories and subscriptions of the current user.
     * 
     * @param unread Returns only subscriptions having unread articles
     * @return Response
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response list(
            @QueryParam("unread") boolean unread) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Search this user's subscriptions
        FeedSubscriptionCriteria feedSubscriptionCriteria = new FeedSubscriptionCriteria()
                .setUserId(principal.getId())
                .setUnread(unread);
        
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);
        
        // Get the root category
        CategoryDao categoryDao = new CategoryDao();
        Category rootCategory = categoryDao.getRootCategory(principal.getId());
        
        // Get all categories
        List<Category> allCategories = categoryDao.findByUserId(principal.getId());
        
        // Build category tree
        JSONObject rootCategoryJson = new JSONObject();
        rootCategoryJson.put("id", rootCategory.getId());
        rootCategoryJson.put("name", rootCategory.getName());
        rootCategoryJson.put("categories", buildCategoryTree(allCategories, feedSubscriptionList, rootCategory.getId()));
        
        // Now we need to add subscriptions to the root category
        List<JSONObject> subscriptions = new ArrayList<JSONObject>();
        for (FeedSubscriptionDto feedSubscription : feedSubscriptionList) {
            JSONObject subscription = new JSONObject();
            if (rootCategory.getId().equals(feedSubscription.getCategoryId())) {
                subscription.put("id", feedSubscription.getId());
                subscription.put("title", feedSubscription.getFeedSubscriptionTitle());
                subscription.put("url", feedSubscription.getFeedRssUrl());
                subscription.put("unread_count", feedSubscription.getUnreadUserArticleCount());
                subscription.put("sync_fail_count", feedSubscription.getSynchronizationFailCount());
                subscriptions.add(subscription);
            }
        }
        rootCategoryJson.put("subscriptions", subscriptions);
        
        // Build the response
        List<JSONObject> rootCategories = new ArrayList<JSONObject>();
        rootCategories.add(rootCategoryJson);
        
        // Calculate total unread count
        int totalUnreadCount = 0;
        for (FeedSubscriptionDto feedSubscription : feedSubscriptionList) {
            totalUnreadCount += feedSubscription.getUnreadUserArticleCount();
        }
        
        JSONObject response = new JSONObject();
        response.put("categories", rootCategories);
        response.put("unread_count", totalUnreadCount);
        return Response.ok().entity(response).build();
    }
    
    /**
     * Recursively builds the category tree with subscriptions.
     * 
     * @param allCategories List of all categories
     * @param feedSubscriptionList List of all feed subscriptions
     * @param parentId Parent category ID
     * @return List of category JSON objects
     */
    private List<JSONObject> buildCategoryTree(List<Category> allCategories, List<FeedSubscriptionDto> feedSubscriptionList, String parentId) throws JSONException {
        List<JSONObject> children = new ArrayList<JSONObject>();
        
        // Add subcategories
        for (Category category : allCategories) {
            if (parentId.equals(category.getParentId())) {
                JSONObject categoryJson = new JSONObject();
                categoryJson.put("id", category.getId());
                categoryJson.put("name", category.getName());
                categoryJson.put("folded", category.isFolded());
                categoryJson.put("categories", buildCategoryTree(allCategories, feedSubscriptionList, category.getId()));
                
                // Add subscriptions for this category
                List<JSONObject> subscriptions = new ArrayList<JSONObject>();
                int categoryUnreadCount = 0;
                for (FeedSubscriptionDto feedSubscription : feedSubscriptionList) {
                    if (category.getId().equals(feedSubscription.getCategoryId())) {
                        JSONObject subscription = new JSONObject();
                        subscription.put("id", feedSubscription.getId());
                        subscription.put("title", feedSubscription.getFeedSubscriptionTitle());
                        subscription.put("url", feedSubscription.getFeedRssUrl());
                        subscription.put("unread_count", feedSubscription.getUnreadUserArticleCount());
                        subscription.put("sync_fail_count", feedSubscription.getSynchronizationFailCount());
                        subscriptions.add(subscription);
                        categoryUnreadCount += feedSubscription.getUnreadUserArticleCount();
                    }
                }
                categoryJson.put("subscriptions", subscriptions);
                categoryJson.put("unread_count", categoryUnreadCount);
                children.add(categoryJson);
            }
        }
        
        return children;
    }
    
    /**
     * Returns the subscription informations and paginated articles.
     * 
     * @param id Subscription ID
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
        
        // Get the subscription
        FeedSubscriptionCriteria feedSubscriptionCriteria = new FeedSubscriptionCriteria()
                .setId(id)
                .setUserId(principal.getId());
        
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);
        if (feedSubscriptionList.isEmpty()) {
            throw new ClientException("SubscriptionNotFound", MessageFormat.format("Subscription not found: {0}", id));
        }
        FeedSubscriptionDto feedSubscription = feedSubscriptionList.iterator().next();

        // Get the articles
        UserArticleDao userArticleDao = new UserArticleDao();
        UserArticleCriteria userArticleCriteria = new UserArticleCriteria()
                .setUnread(unread)
                .setUserId(principal.getId())
                .setSubscribed(true)
                .setVisible(true)
                .setFeedId(feedSubscription.getFeedId());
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

        JSONObject subscription = new JSONObject();
        subscription.put("title", feedSubscription.getFeedSubscriptionTitle());
        subscription.put("feed_title", feedSubscription.getFeedTitle());
        subscription.put("url", feedSubscription.getFeedUrl());
        subscription.put("rss_url", feedSubscription.getFeedRssUrl());
        subscription.put("description", feedSubscription.getFeedDescription());
        subscription.put("category_id", feedSubscription.getCategoryId());
        subscription.put("category_name", feedSubscription.getCategoryName());
        subscription.put("create_date", feedSubscription.getCreateDate().getTime());
        response.put("subscription", subscription);
        
        List<JSONObject> articles = new ArrayList<JSONObject>();
        for (UserArticleDto userArticle : paginatedList.getResultList()) {
            articles.add(ArticleAssembler.asJson(userArticle));
        }
        response.put("articles", articles);

        return Response.ok().entity(response).build();
    }
    
    /**
     * Returns the subscription synchronizations.
     * 
     * @param id Subscription ID
     * @return Response
     */
    @GET
    @Path("{id: [a-z0-9\\-]+}/sync")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getSynchronization(
            @PathParam("id") String id) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Get the subscription
        FeedSubscriptionCriteria feedSubscriptionCriteria = new FeedSubscriptionCriteria()
                .setId(id)
                .setUserId(principal.getId());
        
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);
        if (feedSubscriptionList.isEmpty()) {
            throw new ClientException("SubscriptionNotFound", MessageFormat.format("Subscription not found: {0}", id));
        }
        FeedSubscriptionDto feedSubscription = feedSubscriptionList.iterator().next();

        // Get the feed synchronization
        FeedSynchronizationDao feedSynchronizationDao = new FeedSynchronizationDao();
        List<FeedSynchronization> feedSynchronizationList = feedSynchronizationDao.findByFeedId(feedSubscription.getFeedId());

        // Build the response
        JSONObject response = new JSONObject();

        List<JSONObject> synchronizationsJson = new ArrayList<JSONObject>();
        for (FeedSynchronization feedSynchronization : feedSynchronizationList) {
            JSONObject synchronizationJson = new JSONObject();
            synchronizationJson.put("success", feedSynchronization.isSuccess());
            synchronizationJson.put("message", feedSynchronization.getMessage());
            synchronizationJson.put("duration", feedSynchronization.getDuration());
            synchronizationJson.put("create_date", feedSynchronization.getCreateDate().getTime());
            synchronizationsJson.add(synchronizationJson);
        }
        response.put("synchronizations", synchronizationsJson);

        return Response.ok().entity(response).build();
    }
    
    /**
     * Adds a subscription to a feed.
     * 
     * @param url URL of a feed, or a web page referencing a feed 
     * @param title Feed title
     * @return Response
     */
    @PUT
    @Produces(MediaType.APPLICATION_JSON)
    public Response add(
            @FormParam("url") String url,
            @FormParam("news_topic") String news_topic,
            @FormParam("title") String title) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Validate input data
        ValidationUtil.validateRequired(url, "url");
        url = ValidationUtil.validateHttpUrl(url, "url");
        title = ValidationUtil.validateLength(title, "title", null, 100, true);
        news_topic = ValidationUtil.validateNewsTopic(news_topic, "news_topic");
        if (news_topic != null && !news_topic.equals("none")) {
            url = "https://newsapi.org/v2/everything?q=" + news_topic + "&apiKey=d2ded3461cf74f969eb464d429e31fc7";
        }
        url = ValidationUtil.validateHttpUrl(url, "url");
        title = ValidationUtil.validateLength(title, "title", null, 100, true);
        
        // Check if the user is already subscribed to this feed
        FeedSubscriptionCriteria feedSubscriptionCriteria = new FeedSubscriptionCriteria()
                .setUserId(principal.getId())
                .setFeedUrl(url);
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);
        if (!feedSubscriptionList.isEmpty()) {
            throw new ClientException("AlreadySubscribed", "You are already subscribed to this URL");
        }
        
        // Get feed and articles
        Feed feed;
        final FeedService feedService = AppContext.getInstance().getFeedService();
        try {
            feed = feedService.synchronize(url);
        } catch (Exception e) {
            throw new ServerException("FeedError", MessageFormat.format("Error retrieving feed at {0}", url), e);
            // TODO NoFeedFound if it isn't a feed or a page referencing a feed
        }
        
        // Check again that we are not subscribed, in case the page URL was replaced by the feed URL
        feedSubscriptionCriteria = new FeedSubscriptionCriteria()
                .setUserId(principal.getId())
                .setFeedUrl(feed.getRssUrl());
        feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);
        if (!feedSubscriptionList.isEmpty()) {
            throw new ClientException("AlreadySubscribed", "You are already subscribed to this URL");
        }

        // Get the root category
        CategoryDao categoryDao = new CategoryDao();
        Category category = categoryDao.getRootCategory(principal.getId());
        
        // Get the display order
        Integer displayOrder = feedSubscriptionDao.getCategoryCount(category.getId(), principal.getId());
        
        // Create the subscription
        FeedSubscription feedSubscription = new FeedSubscription();
        feedSubscription.setUserId(principal.getId());
        feedSubscription.setFeedId(feed.getId());
        feedSubscription.setCategoryId(category.getId());
        feedSubscription.setOrder(displayOrder);
        feedSubscription.setUnreadCount(0);
        feedSubscription.setTitle(title);
        String feedSubscriptionId = feedSubscriptionDao.create(feedSubscription);
        
        // Create the initial article subscriptions for this user
        EntityManagerUtil.flush();
        feedService.createInitialUserArticle(principal.getId(), feedSubscription);

        JSONObject response = new JSONObject();
        response.put("id", feedSubscriptionId);
        return Response.ok().entity(response).build();
    }

    /**
     * Updates the subscription.
     * 
     * @param id Subscription ID
     * @param title Subscription title (overrides the title set in the RSS feed)
     * @param categoryId Category ID
     * @param order Display order of this subscription in its category
     * @return Response
     */
    @POST
    @Path("{id: [a-z0-9\\-]+}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response update(
            @PathParam("id") String id,
            @FormParam("title") String title,
            @FormParam("category") String categoryId,
            @FormParam("order") Integer order) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Validate input data
        title = ValidationUtil.validateLength(title, "name", 1, 100, true);
        
        // Get the subscription
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        FeedSubscription feedSubscription = feedSubscriptionDao.getFeedSubscription(id, principal.getId());
        if (feedSubscription == null) {
            throw new ClientException("SubscriptionNotFound", MessageFormat.format("Subscription not found: {0}", id));
        }
        
        // Update the subscription
        if (StringUtils.isNotBlank(title)) {
            feedSubscription.setTitle(title);
        }
        if (StringUtils.isNotBlank(categoryId)) {
            CategoryDao categoryDao = new CategoryDao();
            try {
                categoryDao.getCategory(categoryId, principal.getId());
            } catch (NoResultException e) {
                throw new ClientException("CategoryNotFound", MessageFormat.format("Category not found: {0}", categoryId));
            }

            feedSubscription.setCategoryId(categoryId);
        }
        feedSubscriptionDao.update(feedSubscription);
        
        // Reorder categories
        if (order != null) {
            feedSubscriptionDao.reorder(feedSubscription, order);
        }
        

        // Always return ok
        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }

    /**
     * Returns the favicon of this subscription, or the default favicon.
     * 
     * @param id Subscription ID
     * @return Response
     */
    @GET
    @Path("{id: [a-z0-9\\-]+}/favicon")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    public Response favicon(
            @PathParam("id") String id) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Get the subscription
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        final FeedSubscription feedSubscription = feedSubscriptionDao.getFeedSubscription(id, principal.getId());
        if (feedSubscription == null) {
            throw new ClientException("SubscriptionNotFound", MessageFormat.format("Subscription not found: {0}", id));
        }
        
        // Get the favicon
        File faviconDirectory = DirectoryUtil.getFaviconDirectory();
        File[] matchingFiles = faviconDirectory.listFiles((dir, name) -> name.startsWith(feedSubscription.getFeedId()));
        final File faviconFile = matchingFiles.length > 0 ? 
                matchingFiles[0] :
                new File(getClass().getResource("/image/subscription.png").getFile());

        StreamingOutput stream = os -> ByteStreams.copy(new FileInputStream(faviconFile), os);
        return Response.ok(stream)
                .header("Expires", new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z").format(new Date().getTime() + 3600000 * 24 * 7))
                .header("Content-Disposition", MessageFormat.format("attachment; filename=\"{0}\"", faviconFile.getName()))
                .build();
    }
    
    /**
     * Marks all articles in this subscription as read.
     * 
     * @param id Subscription ID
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
        
        // Get the subscription
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        FeedSubscription feedSubscription = feedSubscriptionDao.getFeedSubscription(id, principal.getId());
        if (feedSubscription == null) {
            throw new ClientException("SubscriptionNotFound", MessageFormat.format("Subscription not found: {0}", id));
        }
        
        // Marks all articles as read in this subscription
        UserArticleDao userArticleDao = new UserArticleDao();
        userArticleDao.markAsRead(new UserArticleCriteria()
                .setUserId(principal.getId())
                .setSubscribed(true)
                .setFeedSubscriptionId(id));

        feedSubscriptionDao.updateUnreadCount(feedSubscription.getId(), 0);

        // Always return ok
        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }

    /**
     * Deletes a subscription.
     * 
     * @param id Subscription ID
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

        // Get the subscription
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        FeedSubscription feedSubscription = feedSubscriptionDao.getFeedSubscription(id, principal.getId());
        if (feedSubscription == null) {
            throw new ClientException("SubscriptionNotFound", MessageFormat.format("Subscription not found: {0}", id));
        }
        
        // Delete the subscription
        feedSubscriptionDao.delete(id);
        
        // Always return ok
        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }

    /**
     * Imports some data into the user's account.
     * The content of the file to import must be PUT as multipart/form-data.
     * The file can be either a OPML file, or a ZIP containing an OPML file and some Google Takeout data.
     * 
     * @param fileBodyPart File to import
     * @return Response
     */
    @PUT
    @Consumes("multipart/form-data") 
    @Path("import")
    public Response importFile(
            @FormDataParam("file") FormDataBodyPart fileBodyPart) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        checkBaseFunction(BaseFunction.IMPORT);
        
        // Validate input data
        ValidationUtil.validateRequired(fileBodyPart, "file");

        UserDao userDao = new UserDao();
        User user = userDao.getById(principal.getId());
        
        InputStream in = fileBodyPart.getValueAs(InputStream.class);
        File importFile = null;
        try {
            // Copy the incoming stream content into a temporary file
            importFile = File.createTempFile("reader_opml_import", null);
            IOUtils.copy(in, new FileOutputStream(importFile));
            
            SubscriptionImportedEvent event = new SubscriptionImportedEvent();
            event.setUser(user);
            event.setImportFile(importFile);
            AppContext.getInstance().getImportEventBus().post(event);

            // Always return ok
            JSONObject response = new JSONObject();
            response.put("status", "ok");
            return Response.ok().entity(response).build();
        } catch (Exception e) {
            if (importFile != null) {
                try {
                    importFile.delete();
                } catch (SecurityException e2) {
                    // NOP
                }
            }
            throw new ServerException("ImportError", "Error importing OPML file", e);
        }
    }

    /**
     * Exports all the user's feeds to an OPML file.
     * 
     * @return Response
     */
    @GET
    @Path("export")
    @Produces(MediaType.APPLICATION_XML)
    public Response export() throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }
        
        // Create the XML document
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder;
        try {
            builder = factory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            throw new ServerException("UnknownError", "Error building export file", e);
        }
        DOMImplementation impl = builder.getDOMImplementation();
        Document opmlDocument = impl.createDocument(null, null, null);
        opmlDocument.setXmlStandalone(true);
        Element opmlElement = opmlDocument.createElement("opml");
        opmlElement.setAttribute("version", "1.0");
        opmlDocument.appendChild(opmlElement);

        // Add head element
        Element headElement = opmlDocument.createElement("head");
        opmlElement.appendChild(headElement);

        // Add title element
        Element titleElement = opmlDocument.createElement("title");
        titleElement.setTextContent(MessageUtil.getMessage(principal.getLocale(), "reader.export.title", principal.getName()));
        headElement.appendChild(titleElement);

        // Add body element
        Element bodyElement = opmlDocument.createElement("body");
        opmlElement.appendChild(bodyElement);

        // Search this user's subscriptions
        FeedSubscriptionCriteria feedSubscriptionCriteria = new FeedSubscriptionCriteria()
                .setUserId(principal.getId());
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);
        
        // Add the categories
        String oldCategoryId = null;
        Element categoryOutlineElement = bodyElement;
        for (FeedSubscriptionDto feedSubscription : feedSubscriptionList) {
            String categoryId = feedSubscription.getCategoryId();
            
            if (!categoryId.equals(oldCategoryId)) {
                if (feedSubscription.getCategoryParentId() != null) {
                    categoryOutlineElement = opmlDocument.createElement("outline");
                    categoryOutlineElement.setAttribute("title", feedSubscription.getCategoryName());
                    categoryOutlineElement.setAttribute("text", feedSubscription.getCategoryName());
                    bodyElement.appendChild(categoryOutlineElement);
                } else {
                    categoryOutlineElement = bodyElement;
                }
            }
            Element subscriptionOutlineElement = opmlDocument.createElement("outline");
            subscriptionOutlineElement.setAttribute("type", "rss");
            subscriptionOutlineElement.setAttribute("title", feedSubscription.getFeedSubscriptionTitle());
            subscriptionOutlineElement.setAttribute("text", feedSubscription.getFeedSubscriptionTitle());
            subscriptionOutlineElement.setAttribute("xmlUrl", feedSubscription.getFeedRssUrl());
            subscriptionOutlineElement.setAttribute("htmlUrl", feedSubscription.getFeedUrl());
            categoryOutlineElement.appendChild(subscriptionOutlineElement);
            
            oldCategoryId = categoryId;
        }

        ResponseBuilder response = Response.ok();
        final String fileName = "subscriptions.xml";
        response.header("Content-Disposition", MessageFormat.format("attachment; filename=\"{0}\"", fileName));

        DOMSource domSource = new DOMSource(opmlDocument);
        return response.entity(domSource).build();
    }

    /**
     * Transfers an article from one feed to another.
     * This happens in between two feeds of a single user.
     * 
     * @param id From Feed ID
     * @param id2 To Feed Title
     * @param article ID of the Article to transfer
     * @return Response
     */
    @POST
    @Path("{id: [a-zA-Z0-9\\-._~:?#\\[\\]@!$&'()*+,;=]+}/{id2: [a-zA-Z0-9\\-._~:?#\\[\\]@!$&'()*+,;=]+}/{article: [a-zA-Z0-9\\-._~:?#\\[\\]@!$&'()*+,;=]+}/transfer")
    @Produces(MediaType.APPLICATION_JSON)
    public Response transfer(
            @PathParam("id") String id,
            @PathParam("id2") String id2,
            @PathParam("article") String article) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        // Get the feed subscriptions by title
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        FeedSubscriptionCriteria toFeedCriteria = new FeedSubscriptionCriteria()
                .setUserId(principal.getId())   // happens between same user
                .setFeedUrl("localhost:8080/" + principal.getName() + "/" + id2);

        List<FeedSubscriptionDto> toFeedList = feedSubscriptionDao.findByCriteria(toFeedCriteria);

        if (toFeedList.isEmpty()) {
            throw new ClientException("SubscriptionNotFound", "Destination subscription not found");
        }

        FeedSubscription fromFeed = feedSubscriptionDao.getFeedSubscription(id, principal.getId());
        if (fromFeed == null) {
            throw new ClientException("SubscriptionNotFound", "Source subscription not found");
        }

        FeedSubscriptionDto toFeed = toFeedList.get(0);

        // Get the article from the fromFeed
        UserArticleDao userArticleDao = new UserArticleDao();
        UserArticle userArticle = userArticleDao.getUserArticle(article, principal.getId());
        if (userArticle == null) {
            throw new ClientException("ArticleNotFound", "Article not found in the source feed");
        }

        UserArticleCriteria newCriteria = new UserArticleCriteria()
                .setUserId(principal.getId())
                .setArticleId(userArticle.getArticleId());
        List<UserArticleDto> oldArticles = userArticleDao.findByCriteria(newCriteria);
        if (oldArticles.isEmpty()) {
            throw new ClientException("ArticleNotFound", "Article not found in the source feed");
        }

        UserArticleDto oldUserArticle = oldArticles.get(0);

        ArticleDao articleDao = new ArticleDao();
        ArticleCriteria newArticleCriteria = new ArticleCriteria()
                .setId(oldUserArticle.getArticleId());
        List<ArticleDto> articles = articleDao.findByCriteria(newArticleCriteria);
        if (articles.isEmpty()) {
            throw new ClientException("ArticleNotFound", "Article not found in the source feed");
        }

        ArticleDto NewArticleDto = articles.get(0);
        System.err.println("NewArticleDto: " + NewArticleDto.getId());
        System.err.println("NewArticleDto: " + NewArticleDto.getTitle());
        System.err.println("NewArticleDto: " + NewArticleDto.getDescription());

        Article newArticle = new ArticleBuilder()
            .setId(oldUserArticle.getArticleId())
            .setTitle(oldUserArticle.getArticleTitle())
            .setDescription(oldUserArticle.getArticleDescription())
            .setUrl(oldUserArticle.getArticleUrl())
            .setPublicationDate(new Date())
            .setCreator(oldUserArticle.getArticleCreator())
            .setFeedId(toFeed.getFeedId())
            .setGuid(oldUserArticle.getArticleGuid())
            .build();
        ArticleDao newArticleDao = new ArticleDao();
        newArticleDao.create(newArticle);
        EntityManagerUtil.flush();

        UserArticle newUserArticle = new UserArticleBuilder()
            .setArticleId(newArticle.getId())
            .setUserId(principal.getId())
            .build();
        userArticleDao.create(newUserArticle);

        toFeed.setUnreadUserArticleCount(toFeed.getUnreadUserArticleCount() - 1);
        feedSubscriptionDao.updateUnreadCount(toFeed.getId(), toFeed.getUnreadUserArticleCount());

        ArticleCreatedAsyncEvent articleCreatedAsyncEvent = new ArticleCreatedAsyncEvent();
        articleCreatedAsyncEvent.setArticleList(Lists.newArrayList(newArticle));
        AppContext.getInstance().getAsyncEventBus().post(articleCreatedAsyncEvent);
        
        // Always return ok
        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }


    /**
     * returns the list of feeds that are created by the user
     * @return Response
     */
    @GET
    @Path("myfeeds")
    @Produces(MediaType.APPLICATION_JSON)
    public Response myfeeds() throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        JSONObject response = new JSONObject();
        response.put("status", "ok");
        
        // Get the subscription
        FeedSubscriptionCriteria feedSubscriptionCriteria = new FeedSubscriptionCriteria()
            .setUserId(principal.getId());
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);

        int count = 0;
        for (FeedSubscriptionDto feedSubscription : feedSubscriptionList) {
            String feed_url = feedSubscription.getFeedUrl();
            String feed_title = feedSubscription.getFeedTitle();
            if (feed_url.startsWith("localhost:8080")) {
                response.put(count + "", feed_title);
                count++;
            }
        }
 
        return Response.ok().entity(response).build();
    }

    /**
     * creates feed with the given title and keeps all the urls as localhost:8080/username/title
     * 
     * @param title feed title as QueryParam
     * @return Response as JSON
     */
    @GET
    @Path("createfeed")
    @Produces(MediaType.APPLICATION_JSON)
    public Response createfeed(
        @QueryParam("title") String title
    ) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        FeedSubscriptionCriteria feedSubscriptionCriteria = new FeedSubscriptionCriteria()
                .setUserId(principal.getId())
                .setFeedUrl("localhost:8080/" + principal.getName() + "/" + title);
        FeedSubscriptionDao feedSubscriptionDao = new FeedSubscriptionDao();
        List<FeedSubscriptionDto> feedSubscriptionList = feedSubscriptionDao.findByCriteria(feedSubscriptionCriteria);
        if (!feedSubscriptionList.isEmpty()) {
            throw new ClientException("AlreadySubscribed", "You are already subscribed to this URL");
        }

        FeedDao feedDao = new FeedDao();
        Feed feed = new Feed();
        feed.setId("localhost:8080/" + principal.getName() + "/" + title);
        feed.setUrl("localhost:8080/" + principal.getName() + "/" + title);
        feed.setBaseUri("localhost:8080/" + principal.getName() + "/" + title);
        feed.setRssUrl("localhost:8080/" + principal.getName() + "/" + title);
        feed.setTitle(StringUtils.abbreviate(title, 100));
        feed.setDescription(StringUtils.abbreviate("user created feed", 4000));
        feed.setLastFetchDate(new Date());
        feedDao.create(feed);
        EntityManagerUtil.flush();

        // Try to download the feed's favicon
        FaviconUpdateRequestedEvent faviconUpdateRequestedEvent = new FaviconUpdateRequestedEvent();
        faviconUpdateRequestedEvent.setFeed(feed);
        AppContext.getInstance().getAsyncEventBus().post(faviconUpdateRequestedEvent);

        // Get the root category
        CategoryDao categoryDao = new CategoryDao();
        Category category = categoryDao.getRootCategory(principal.getId());
        
        // Get the display order
        Integer displayOrder = feedSubscriptionDao.getCategoryCount(category.getId(), principal.getId());

        // Create the subscription
        FeedSubscription feedSubscription = new FeedSubscription();
        feedSubscription.setUserId(principal.getId());
        feedSubscription.setFeedId(feed.getId());

        feedSubscription.setCategoryId(category.getId());
        feedSubscription.setOrder(displayOrder);
        feedSubscription.setUnreadCount(0);
        feedSubscription.setTitle(title);
        feedSubscriptionDao.create(feedSubscription);

        // Create the initial article subscriptions for this user
        final FeedService feedService = AppContext.getInstance().getFeedService();
        EntityManagerUtil.flush();
        feedService.createInitialUserArticle(principal.getId(), feedSubscription);

        JSONObject response = new JSONObject();
        response.put("status", "ok");
        return Response.ok().entity(response).build();
    }

    /**
     * Transfers an article from one feed to another.
     * This happens in between two feeds of a single user.
     * 
     * @queryparam user1name user1name
     * @queryparam feedtitle feedtitle
     * @return Response
     */
    @POST
    @Path("subscribefeed")
    @Produces(MediaType.APPLICATION_JSON)
    public Response subscribefeed(
        @FormParam("FromUserName") String fromUserName,
        @FormParam("FeedTitle") String feedTitle
    ) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        try {
            CommandInvoker invoker = new CommandInvoker();

            // Create and add commands
            FindFeedCommand findFeed = new FindFeedCommand(fromUserName, feedTitle);
            FeedDto foundFeed = findFeed.execute();  // Execute immediately since we need the result

            CreateSubscriptionCommand createSubscription = new CreateSubscriptionCommand(foundFeed, principal, feedTitle);
            FeedSubscription subscription = createSubscription.execute();  // Execute immediately

            InitializeUserArticlesCommand initializeUserArticles = new InitializeUserArticlesCommand(subscription, principal);

            // Queue the remaining commands for execution
            invoker.addCommand(initializeUserArticles);
            invoker.executeAll();

            JSONObject response = new JSONObject();
            response.put("status", "ok");
            return Response.ok().entity(response).build();
        } catch (RuntimeException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new JSONObject().put("error", e.getMessage()))
                .build();
        }
    }
}

