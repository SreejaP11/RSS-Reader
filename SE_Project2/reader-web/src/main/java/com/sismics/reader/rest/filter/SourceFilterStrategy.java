package com.sismics.reader.rest.filter;

import com.sismics.reader.core.dao.jpa.criteria.FeedSubscriptionCriteria;
import com.sismics.reader.core.dao.jpa.FeedSubscriptionDao;
import com.sismics.reader.core.dao.jpa.dto.FeedSubscriptionDto;
import java.util.*;

/**
 * Strategy for filtering feeds by source.
 */
public class SourceFilterStrategy implements FeedFilterStrategy {
    private final FeedSubscriptionDao feedSubscriptionDao;

    public SourceFilterStrategy() {
        this.feedSubscriptionDao = new FeedSubscriptionDao();
    }

    @Override
    public List<FeedSubscriptionDto> applyFilter(FeedSubscriptionCriteria criteria, 
                                               List<String> categoryIds, 
                                               List<String> sourceIds) {
        Set<FeedSubscriptionDto> uniqueFeeds = new HashSet<>();
        
        if (sourceIds != null && !sourceIds.isEmpty()) {
            for (String sourceId : sourceIds) {
                FeedSubscriptionCriteria sourceCriteria = new FeedSubscriptionCriteria()
                        .setId(sourceId);
                uniqueFeeds.addAll(feedSubscriptionDao.findByCriteria(sourceCriteria));
            }
        }
        
        return new ArrayList<>(uniqueFeeds);
    }
}
