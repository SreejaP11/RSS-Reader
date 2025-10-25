package com.sismics.reader.core.model;

import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import java.util.ArrayList;
import java.util.List;

/**
 * Leaf component representing a subscription in the category tree.
 */
public class SubscriptionLeaf implements CategoryComponent {
    private final FeedSubscriptionDto subscription;
    private final int nestingLevel;
    
    public SubscriptionLeaf(FeedSubscriptionDto subscription, int nestingLevel) {
        this.subscription = subscription;
        this.nestingLevel = nestingLevel;
    }
    
    @Override
    public String getId() {
        return subscription.getId();
    }
    
    @Override
    public String getName() {
        return subscription.getFeedSubscriptionTitle();
    }
    
    @Override
    public String getParentId() {
        return subscription.getCategoryId();
    }
    
    @Override
    public int getUnreadCount() {
        return subscription.getUnreadUserArticleCount();
    }
    
    @Override
    public int getTotalArticleCount() {
        return 1; // A subscription represents one feed
    }
    
    @Override
    public int getNestingLevel() {
        return nestingLevel;
    }
    
    @Override
    public List<CategoryComponent> getChildren() {
        return new ArrayList<>(); // Leaf nodes have no children
    }
    
    @Override
    public void addChild(CategoryComponent child) {
        throw new UnsupportedOperationException("Cannot add children to a leaf node");
    }
    
    @Override
    public void removeChild(CategoryComponent child) {
        throw new UnsupportedOperationException("Cannot remove children from a leaf node");
    }
    
    @Override
    public boolean isFolded() {
        return false; // Leaf nodes cannot be folded
    }
    
    @Override
    public void setFolded(boolean folded) {
        throw new UnsupportedOperationException("Cannot fold a leaf node");
    }
    
    public FeedSubscriptionDto getSubscription() {
        return subscription;
    }
} 