package com.sismics.reader.rest.filter;

import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import java.util.List;

/**
 * Strategy interface for filtering feeds.
 */
public interface FeedFilterStrategy {
    /**
     * Applies filtering criteria to get filtered feeds.
     * @param criteria The base feed criteria.
     * @param categoryIds List of category IDs to filter by.
     * @param sourceIds List of source IDs to filter by.
     * @return List of filtered feeds.
     */
    List<FeedSubscriptionDto> applyFilter(FeedSubscriptionCriteria criteria, 
                                        List<String> categoryIds, 
                                        List<String> sourceIds);
}