package com.sismics.reader.rest.resource;

import com.sismics.reader.core.service.DuplicateDetectionService;
import com.sismics.reader.core.model.jpa.UserArticle;
import com.sismics.reader.core.dao.jpa.UserArticleDao;
import com.sismics.reader.core.dao.jpa.criteria.UserArticleCriteria;
import com.sismics.reader.core.dao.jpa.dto.UserArticleDto;
import com.sismics.rest.exception.ClientException;
import com.sismics.rest.exception.ForbiddenClientException;
import com.sismics.rest.exception.ServerException;
import com.sismics.util.filter.TokenBasedSecurityFilter;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;

import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.List;

/**
 * Duplicate detection REST resource.
 */
@Path("/duplicate")
public class DuplicateDetectionResource extends BaseResource {
    private final DuplicateDetectionService duplicateDetectionService = new DuplicateDetectionService();

    /**
     * Checks if two articles are duplicates.
     *
     * @param articleId1 First article ID
     * @param articleId2 Second article ID
     * @return Response containing similarity score
     */
    @POST
    @Path("/check")
    @Produces(MediaType.APPLICATION_JSON)
    public Response checkDuplicate(
            @FormParam("articleId1") String articleId1,
            @FormParam("articleId2") String articleId2) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        // // Log the received IDs
        // System.out.println("Received article IDs:");
        // System.out.println("Article 1 ID: " + articleId1);
        // System.out.println("Article 2 ID: " + articleId2);

        // Get the first article
        UserArticleDao userArticleDao = new UserArticleDao();
        UserArticleCriteria criteria1 = new UserArticleCriteria()
                .setUserId(principal.getId())
                .setUserArticleId(articleId1);
        List<UserArticleDto> articles1 = userArticleDao.findByCriteria(criteria1);
        
        // Log the search results
        // System.out.println("Found " + articles1.size() + " articles for ID 1");
        // if (!articles1.isEmpty()) {
        //     System.out.println("Article 1 title: " + articles1.get(0).getArticleTitle());
        // }
        
        if (articles1.isEmpty()) {
            throw new ClientException("ArticleNotFound", MessageFormat.format("Article not found: {0}", articleId1));
        }
        UserArticleDto article1 = articles1.get(0);

        // Get the second article
        UserArticleCriteria criteria2 = new UserArticleCriteria()
            .setUserId(principal.getId())
            .setUserArticleId(articleId2);
        List<UserArticleDto> articles2 = userArticleDao.findByCriteria(criteria2);
        
        // Log the search results
        // System.out.println("Found " + articles2.size() + " articles for ID 2");
        // if (!articles2.isEmpty()) {
        //     System.out.println("Article 2 title: " + articles2.get(0).getArticleTitle());
        // }
        
        if (articles2.isEmpty()) {
            throw new ClientException("ArticleNotFound", MessageFormat.format("Article not found: {0}", articleId2));
        }
        UserArticleDto article2 = articles2.get(0);

        // Check for duplicates
        try {
            double similarity = duplicateDetectionService.checkDuplicate(article1, article2);
            // System.out.println("Similarity score: " + similarity);
            
            JSONObject response = new JSONObject();
            response.put("similarity_score", similarity);
            response.put("is_duplicate", similarity > 0.8); // Consider articles duplicate if similarity > 80%
            
            return Response.ok().entity(response).build();
        } catch (IOException e) {
            System.err.println("Error checking for duplicates: " + e.getMessage());
            e.printStackTrace();
            throw new ServerException("DuplicateCheckError", "Error checking for duplicates: " + e.getMessage());
        }
    }
}   