package com.sismics.reader.rest.filter;

import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.FeedSubscriptionDao;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import java.util.*;

/**
 * Strategy for filtering feeds by both category and source.
 */
public class CombinedFilterStrategy implements FeedFilterStrategy {
    private final FeedSubscriptionDao feedSubscriptionDao;
    private final CategoryFilterStrategy categoryStrategy;
    private final SourceFilterStrategy sourceStrategy;

    public CombinedFilterStrategy() {
        this.feedSubscriptionDao = new FeedSubscriptionDao();
        this.categoryStrategy = new CategoryFilterStrategy();
        this.sourceStrategy = new SourceFilterStrategy();
    }

    @Override
    public List<FeedSubscriptionDto> applyFilter(FeedSubscriptionCriteria criteria, 
                                               List<String> categoryIds, 
                                               List<String> sourceIds) {
        Set<FeedSubscriptionDto> uniqueFeeds = new HashSet<>();
        
        // Get feeds from both category and source filters
        uniqueFeeds.addAll(categoryStrategy.applyFilter(criteria, categoryIds, sourceIds));
        uniqueFeeds.addAll(sourceStrategy.applyFilter(criteria, categoryIds, sourceIds));
        
        return new ArrayList<>(uniqueFeeds);
    }
} 