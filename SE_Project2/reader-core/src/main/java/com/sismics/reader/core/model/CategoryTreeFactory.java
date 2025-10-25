package com.sismics.reader.core.model;

import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import com.sismics.reader.core.model.jpa.Category;
import java.util.*;

/**
 * Factory class to build the category tree using the composite pattern.
 */
public class CategoryTreeFactory {
    /**
     * Builds a category tree from a list of categories and subscriptions.
     * 
     * @param categories List of categories
     * @param subscriptions List of subscriptions
     * @return Root category component
     */
    public static CategoryComponent buildTree(List<Category> categories, List<FeedSubscriptionDto> subscriptions) {
        // Create a map of category ID to CategoryComposite
        Map<String, CategoryComposite> categoryMap = new HashMap<>();
        
        // First pass: create all category composites
        for (Category category : categories) {
            int nestingLevel = calculateNestingLevel(category, categories);
            categoryMap.put(category.getId(), new CategoryComposite(category, nestingLevel));
        }
        
        // Second pass: build the tree structure
        CategoryComponent root = null;
        for (Category category : categories) {
            CategoryComposite composite = categoryMap.get(category.getId());
            
            if (category.getParentId() == null) {
                root = composite;
            } else {
                CategoryComposite parent = categoryMap.get(category.getParentId());
                if (parent != null) {
                    parent.addChild(composite);
                }
            }
        }
        
        // Third pass: add subscriptions to their categories
        for (FeedSubscriptionDto subscription : subscriptions) {
            CategoryComposite parent = categoryMap.get(subscription.getCategoryId());
            if (parent != null) {
                int nestingLevel = parent.getNestingLevel() + 1;
                parent.addChild(new SubscriptionLeaf(subscription, nestingLevel));
            }
        }
        
        return root;
    }
    
    /**
     * Calculates the nesting level of a category by counting its ancestors.
     */
    private static int calculateNestingLevel(Category category, List<Category> allCategories) {
        int level = 0;
        String parentId = category.getParentId();
        
        while (parentId != null) {
            level++;
            parentId = findParentId(parentId, allCategories);
        }
        
        return level;
    }
    
    /**
     * Finds the parent ID of a category.
     */
    private static String findParentId(String categoryId, List<Category> allCategories) {
        for (Category category : allCategories) {
            if (category.getId().equals(categoryId)) {
                return category.getParentId();
            }
        }
        return null;
    }
} 