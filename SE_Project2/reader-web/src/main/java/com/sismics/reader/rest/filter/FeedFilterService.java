package com.sismics.reader.rest.filter;

import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.FeedSubscriptionDao;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import com.sismics.reader.core.model.jpa.Feed;

import java.util.*;

/**
 * Service for filtering feeds based on various criteria.
 */
public class FeedFilterService {
    private final FeedSubscriptionDao feedSubscriptionDao;
    private FeedFilterStrategy filterStrategy;

    public FeedFilterService() {
        this.feedSubscriptionDao = new FeedSubscriptionDao();
    }

    /**
     * Sets the filtering strategy based on user input.
     * @param categoryIds The selected category IDs.
     * @param sourceIds The selected source IDs.
     */
    public void setFilterStrategy(List<String> categoryIds, List<String> sourceIds) {
        boolean hasCategories = categoryIds != null && !categoryIds.isEmpty();
        boolean hasSources = sourceIds != null && !sourceIds.isEmpty();

        if (hasCategories && hasSources) {
            this.filterStrategy = new CombinedFilterStrategy();
        } else if (hasCategories) {
            this.filterStrategy = new CategoryFilterStrategy();
        } else if (hasSources) {
            this.filterStrategy = new SourceFilterStrategy();
        } else {
            this.filterStrategy = null; // No filtering
        }
    }

    /**
     * Retrieves filtered feeds based on the criteria.
     * @param criteria The feed subscription criteria.
     * @param categoryIds List of category IDs to filter by.
     * @param sourceIds List of source IDs to filter by.
     * @return List of filtered feeds.
     */
    public List<FeedSubscriptionDto> getFilteredFeeds(FeedSubscriptionCriteria criteria, 
                                                     List<String> categoryIds, 
                                                     List<String> sourceIds) {
        // Set the appropriate filter strategy
        setFilterStrategy(categoryIds, sourceIds);
        
        // Apply the filter strategy if one is set
        if (filterStrategy != null) {
            return filterStrategy.applyFilter(criteria, categoryIds, sourceIds);
        }
        
        // If no strategy is set, return empty list
        return new ArrayList<>();
    }
}
