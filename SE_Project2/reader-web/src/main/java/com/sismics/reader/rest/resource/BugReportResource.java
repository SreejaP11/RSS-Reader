package com.sismics.reader.rest.resource;

import com.sismics.reader.rest.constant.BaseFunction;
import com.sismics.reader.rest.manager.BugReportManager;
import com.sismics.reader.rest.model.BugReport;
import com.sismics.rest.exception.ClientException;
import com.sismics.rest.exception.ForbiddenClientException;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.stream.Collectors;

@Path("/bugreport")
public class BugReportResource extends BaseResource {

    /**
     * Create a new bug report.
     *
     * @param description Bug description
     * @return Response
     */
    @PUT
    @Produces(MediaType.APPLICATION_JSON)
    public Response create(
            @FormParam("description") String description) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        // Validate input data
        if (description == null || description.trim().isEmpty()) {
            throw new ClientException("ValidationError", "Description cannot be empty");
        }

        // Create the bug report
        BugReport bugReport = BugReportManager.getInstance()
                .createBugReport(description, principal.getId());

        // Return the bug report
        JSONObject response = new JSONObject()
                .put("id", bugReport.getId())
                .put("description", bugReport.getDescription())
                .put("timestamp", bugReport.getTimestamp().getTime());

        return Response.ok().entity(response).build();
    }

    /**
     * Create a new bug report with PUT at specific path.
     *
     * @param description Bug description
     * @return Response
     */
    @PUT
    @Path("create")
    @Produces(MediaType.APPLICATION_JSON)
    public Response createPut(
            @FormParam("description") String description) throws JSONException {
        return create(description);
    }

    /**
     * Delete a bug report.
     *
     * @param id Bug report ID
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

        // Check if the user is admin
        boolean isAdmin = hasBaseFunction(BaseFunction.ADMIN);

        // Delete the bug report using the isAdmin flag
        boolean deleted = BugReportManager.getInstance()
                .deleteBugReport(id, principal.getId(), isAdmin);

        if (!deleted) {
            throw new ClientException("BugReportNotFound", "Bug report not found or not owned by session user");
        }

        // Return OK
        JSONObject response = new JSONObject()
                .put("status", "ok");

        return Response.ok().entity(response).build();
    }

    /**
     * Resolve a bug report (admin only).
     *
     * @param id Bug report ID
     * @return Response
     */
    @POST
    @Path("{id: [a-z0-9\\-]+}/resolve")
    @Produces(MediaType.APPLICATION_JSON)
    public Response resolve(
            @PathParam("id") String id) throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        // Check if the user is admin
        checkBaseFunction(BaseFunction.ADMIN);

        // Resolve the bug report
        boolean resolved = BugReportManager.getInstance()
                .resolveBugReport(id);

        if (!resolved) {
            throw new ClientException("BugReportNotFound", "Bug report not found");
        }

        // Return OK
        JSONObject response = new JSONObject()
                .put("status", "ok");

        return Response.ok().entity(response).build();
    }

    /**
     * Returns all bug reports (admin) or user's bug reports.
     *
     * @return Response
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response list() throws JSONException {
        if (!authenticate()) {
            throw new ForbiddenClientException();
        }

        List<BugReport> bugReports;
        if (hasBaseFunction(BaseFunction.ADMIN)) {
            // Admin sees all bug reports
            bugReports = BugReportManager.getInstance().getAllBugReports();
        } else {
            // User sees only their bug reports
            bugReports = BugReportManager.getInstance().getUserBugReports(principal.getId());
        }

        // Build the response
        JSONObject response = new JSONObject();
        response.put("bug_reports", bugReports.stream()
                .map(report -> {
                    try {
                        return new JSONObject()
                                .put("id", report.getId())
                                .put("description", report.getDescription())
                                .put("timestamp", report.getTimestamp().getTime())
                                .put("resolved", report.isResolved());
                    } catch (JSONException e) {
                        return null;
                    }
                })
                .filter(json -> json != null)
                .collect(Collectors.toList()));

        return Response.ok().entity(response).build();
    }

    /**
     * Create a new bug report (POST method).
     *
     * @param description Bug description
     * @return Response
     */
    @POST
    @Produces(MediaType.APPLICATION_JSON)
    public Response createPost(
            @FormParam("description") String description) throws JSONException {
        return create(description);
    }
} 