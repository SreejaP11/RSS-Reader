package com.sismics.reader.rest.model;

import java.util.Date;

public class BugReport {
    private String id;
    private String description;
    private String userId;
    private Date timestamp;
    private boolean resolved;

    public BugReport(String id, String description, String userId) {
        this.id = id;
        this.description = description;
        this.userId = userId;
        this.timestamp = new Date();
        this.resolved = false;
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    
    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }
    
    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }
} 