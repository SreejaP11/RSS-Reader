package com.sismics.reader.rest.resource;

import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import com.sismics.reader.rest.assembler.FeedAssembler;
import com.sismics.reader.rest.filter.FeedFilterService;
import com.sismics.reader.rest.resource.BaseResource;
import com.sismics.rest.exception.ForbiddenClientException;
import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.Arrays;
import java.util.List;

/**
 * REST API for retrieving feeds with filtering options.
 */
@Path("/filterfeeds")
public class FeedResource extends BaseResource {
    private final FeedFilterService feedFilterService = new FeedFilterService();
    
    /**
     * Retrieves filtered feeds based on category and/or source.
     * @param categories Comma-separated list of category IDs (optional).
     * @param sources Comma-separated list of source IDs (optional).
     * @return JSON response with filtered feeds.
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getFilteredFeeds(
            @QueryParam("categories") String categories,
            @QueryParam("sources") String sources) throws JSONException {
        
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        // Create criteria with user context
        FeedSubscriptionCriteria criteria = new FeedSubscriptionCriteria()
                .setUserId(principal.getId());

        // Parse category and source IDs
        List<String> categoryList = (categories != null && !categories.isEmpty()) 
                                    ? Arrays.asList(categories.split(",")) : null;
        List<String> sourceList = (sources != null && !sources.isEmpty()) 
                                  ? Arrays.asList(sources.split(",")) : null;
        
        // Get filtered feeds using the appropriate strategy
        List<FeedSubscriptionDto> feeds = feedFilterService.getFilteredFeeds(criteria, categoryList, sourceList);
        
        // Build response
        JSONObject response = new JSONObject();
        JSONArray feedsArray = new JSONArray();
        
        for (FeedSubscriptionDto feed : feeds) {
            feedsArray.put(FeedAssembler.asJson(feed));
        }
        
        response.put("feeds", feedsArray);
        return Response.ok(response).build();
    }
} 