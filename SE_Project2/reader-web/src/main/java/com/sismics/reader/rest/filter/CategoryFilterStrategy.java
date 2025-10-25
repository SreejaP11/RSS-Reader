package com.sismics.reader.rest.filter;

import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.FeedSubscriptionDao;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import java.util.*;

/**
 * Strategy for filtering feeds by category.
 */
public class CategoryFilterStrategy implements FeedFilterStrategy {
    private final FeedSubscriptionDao feedSubscriptionDao;

    public CategoryFilterStrategy() {
        this.feedSubscriptionDao = new FeedSubscriptionDao();
    }

    @Override
    public List<FeedSubscriptionDto> applyFilter(FeedSubscriptionCriteria criteria, 
                                               List<String> categoryIds, 
                                               List<String> sourceIds) {
        Set<FeedSubscriptionDto> uniqueFeeds = new HashSet<>();
        
        if (categoryIds != null && !categoryIds.isEmpty()) {
            for (String categoryId : categoryIds) {
                FeedSubscriptionCriteria categoryCriteria = new FeedSubscriptionCriteria()
                        .setCategoryId(categoryId);
                uniqueFeeds.addAll(feedSubscriptionDao.findByCriteria(categoryCriteria));
            }
        }
        
        return new ArrayList<>(uniqueFeeds);
    }
}
