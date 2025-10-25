package com.sismics.reader.core.model;

import java.util.List;

/**
 * Component interface for the Composite Pattern implementation of categories.
 * This allows treating individual categories and groups of categories uniformly.
 */
public interface CategoryComponent {
    /**
     * Get the ID of the category component.
     */
    String getId();
    
    /**
     * Get the name of the category component.
     */
    String getName();
    
    /**
     * Get the parent ID of the category component.
     */
    String getParentId();
    
    /**
     * Get the unread count for this category and its children.
     */
    int getUnreadCount();
    
    /**
     * Get the total article count for this category and its children.
     */
    int getTotalArticleCount();
    
    /**
     * Get the level of nesting (0 for root, 1 for first level, etc.).
     */
    int getNestingLevel();
    
    /**
     * Get child components (categories or subscriptions).
     */
    List<CategoryComponent> getChildren();
    
    /**
     * Add a child component.
     */
    void addChild(CategoryComponent child);
    
    /**
     * Remove a child component.
     */
    void removeChild(CategoryComponent child);
    
    /**
     * Check if this component is folded/collapsed.
     */
    boolean isFolded();
    
    /**
     * Set the folded/collapsed state.
     */
    void setFolded(boolean folded);
} 