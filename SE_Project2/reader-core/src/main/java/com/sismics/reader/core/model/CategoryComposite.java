package com.sismics.reader.core.model;

import com.sismics.reader.core.model.jpa.Category;
import java.util.ArrayList;
import java.util.List;

/**
 * Composite component representing a category that can contain other categories and subscriptions.
 */
public class CategoryComposite implements CategoryComponent {
    private final Category category;
    private final List<CategoryComponent> children;
    private final int nestingLevel;
    private boolean folded;
    
    public CategoryComposite(Category category, int nestingLevel) {
        this.category = category;
        this.children = new ArrayList<>();
        this.nestingLevel = nestingLevel;
        this.folded = category.isFolded();
    }
    
    @Override
    public String getId() {
        return category.getId();
    }
    
    @Override
    public String getName() {
        return category.getName();
    }
    
    @Override
    public String getParentId() {
        return category.getParentId();
    }
    
    @Override
    public int getUnreadCount() {
        int total = 0;
        for (CategoryComponent child : children) {
            total += child.getUnreadCount();
        }
        return total;
    }
    
    @Override
    public int getTotalArticleCount() {
        int total = 0;
        for (CategoryComponent child : children) {
            total += child.getTotalArticleCount();
        }
        return total;
    }
    
    @Override
    public int getNestingLevel() {
        return nestingLevel;
    }
    
    @Override
    public List<CategoryComponent> getChildren() {
        return new ArrayList<>(children);
    }
    
    @Override
    public void addChild(CategoryComponent child) {
        if (child.getNestingLevel() >= 5) {
            throw new IllegalStateException("Maximum nesting level of 5 exceeded");
        }
        children.add(child);
    }
    
    @Override
    public void removeChild(CategoryComponent child) {
        children.remove(child);
    }
    
    @Override
    public boolean isFolded() {
        return folded;
    }
    
    @Override
    public void setFolded(boolean folded) {
        this.folded = folded;
        category.setFolded(folded);
    }
    
    public Category getCategory() {
        return category;
    }
} 