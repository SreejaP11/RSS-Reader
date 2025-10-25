/**
 * Filter functionality.
 */
 r.filter = {
    /**
     * Initialize the filter functionality.
     */
    init: function() {
        // Initialize filter button click handler
        $('#filter-button').click(function() {
            r.filter.showFilterOptions();
        });

        // Initialize filter submit button click handler
        $('#filter-submit-button').click(function() {
            r.filter.applyFilter();
        });

        // Initialize filter cancel button click handler
        $('#filter-cancel-button').click(function() {
            r.filter.hideFilterOptions();
        });
    },

    /**
     * Show the filter options panel.
     */
    showFilterOptions: function() {
        $('#filter-options').removeClass('hidden');
        r.filter.populateFilterOptions();
    },

    /**
     * Hide the filter options panel.
     */
    hideFilterOptions: function() {
        $('#filter-options').addClass('hidden');
        $('#filtered-feeds').addClass('hidden');
    },

    /**
     * Populate the filter options with categories and sources.
     */
    populateFilterOptions: function() {
        // Clear existing options
        $('#category-filters').empty();
        $('#source-filters').empty();

        // Get categories from the subscription list
        function addCategoryToFilters(categoryElement) {
            var categoryId = $(categoryElement).attr('data-category-id');
            var categoryName = $(categoryElement).find('> a .name').text().trim();
            
            // Only add category if it has a name
            if (categoryName) {
                var checkbox = $('<input>').attr({
                    type: 'checkbox',
                    id: 'category-' + categoryId,
                    value: categoryId
                }).on('click', function() {
                    // Handle category click
                });
                var label = $('<label>').attr('for', 'category-' + categoryId).text(categoryName);
                $('#category-filters').append(checkbox, label, $('<br>'));
            }

            // Recursively process child categories
            $(categoryElement).find('> ul > li.category').each(function() {
                addCategoryToFilters(this);
            });
        }

        // Start with root categories
        $('#subscription-list #category-root > li.category').each(function() {
            addCategoryToFilters(this);
        });

        // Get sources from the subscription list
        $('.subscription').each(function() {
            console.log(this)
            var sourceId = this.dataset.subscriptionId;
            var sourceName = $(this).find('.title').text().trim();
            // Only add source if it has a name
            if (sourceName) {
                var checkbox = $('<input>').attr({
                    type: 'checkbox',
                    id: 'subscription-' + sourceId,
                    value: sourceId
                }).on('click', function() {
                    // Handle source click
                });
                var label = $('<label>').attr('for', 'subscription-' + sourceId).text(sourceName);
                $('#source-filters').append(checkbox, label, $('<br>'));
            }
        });

        // Show message if no categories or sources are available
        if ($('#category-filters').is(':empty')) {
            $('#category-filters').append('<p>No categories available</p>');
        }
        if ($('#source-filters').is(':empty')) {
            $('#source-filters').append('<p>No sources available</p>');
        }
    },

    /**
     * Apply the selected filters.
     */
    applyFilter: function() {
        console.log("Hello");
        var selectedCategories = [];
        var selectedSources = [];

        // Get selected categories
        $('#category-filters input:checked').each(function() {
            // alert("You clicked a cate")
            // console.log("logged ; ");
            // Get the ID from the checkbox's id attribute (format: 'category-{id}')
            var categoryId = $(this).attr('id').replace('category-', '');
            selectedCategories.push(categoryId);
        });

        // Get selected sources
        $('#source-filters input:checked').each(function() {
            // Get the ID from the checkbox's id attribute (format: 'subscription-{id}')
            var sourceId = $(this).attr('id').replace('subscription-', '');
            selectedSources.push(sourceId);
        });

        console.log('Selected Categories:', selectedCategories);
        console.log('Selected Sources:', selectedSources);

        // Call the backend API to get filtered feeds
        r.util.ajax({
            url: r.util.url.filter_list,
            type: 'GET',
            data: {
                categories: selectedCategories.join(','),
                sources: selectedSources.join(',')
            },
            done: function(response) {
                r.filter.displayFilteredFeeds(response.feeds);
            }
        });
    },

    /**
     * Display the filtered feeds.
     */
    displayFilteredFeeds: function(feeds) {
        var $filteredFeedsList = $('#filtered-feeds-list');
        $filteredFeedsList.empty();

        if (!feeds || feeds.length === 0) {
            $filteredFeedsList.append('<p>No feeds match the selected criteria.</p>');
        } else {
            feeds.forEach(function(feed) {
                var feedElement = $('<div>').addClass('filtered-feed')
                    .attr('data-feed-id', feed.id)
                    .append($('<span>').addClass('name').text(feed.title))
                    .append($('<span>').addClass('unread-count').text('(' + feed.unread_count + ')'));
                $filteredFeedsList.append(feedElement);
            });

            // Add click event handler for filtered feeds
            $filteredFeedsList.on('click', '.filtered-feed', function() {
                var feedId = $(this).data('feed-id');
                r.filter.loadFeedArticles(feedId);
            });
        }

        $('#filter-options').addClass('hidden');
        $('#filtered-feeds').removeClass('hidden');
    },
    
    /**
     * Load articles for a specific feed.
     */
     loadFeedArticles: function(feedId) {
        // Show loading indicator
        $('#filtered-feeds').addClass('loading');

        // Set up feed context
        r.feed.context.subscriptionId = feedId;
        r.feed.context.url = r.util.url.subscription_get.replace('{id}', feedId);
        r.feed.context.unread = true;

        // Initialize feed container if not already done
        if (!r.feed.cache.container) {
            r.feed.cache.container = $('#feed-container');
        }

        r.feed.cache.container.show().removeClass('hidden').css('display', 'block');

        // Fetch articles for the selected feed
        r.util.ajax({
            url: r.feed.context.url,
            type: 'GET',
            data: {
                // unread: r.feed.context.unread,
                limit: r.feed.context.limit()
            },
            done: function(response) {
                // Clear existing articles
                r.feed.cache.container.empty();
                
                // Add new articles
                if (response.articles && response.articles.length > 0) {
                    response.articles.forEach(function(article) {
                        r.feed.cache.container.append(r.article.build(article));
                    });
                } else {
                    r.feed.cache.container.append('<p>No articles found for this feed.</p>');
                }

                // Update feed context
                r.feed.context.subscriptionId = feedId;
                r.feed.context.subscription = response.subscription;

                // Hide filtered feeds section and filter options
                $('#filtered-feeds').addClass('hidden');
                $('#filter-options').addClass('hidden');

                // Ensure feed container is visible and properly positioned
                $('#feed-container').show().removeClass('hidden').css('display', 'block');

                // Initialize feed view
                r.feed.init();
                
                // Update the URL to reflect the selected feed
                window.location.hash = '#/feed/subscription/' + feedId;

                // Scroll to top and update mode after a short delay
                setTimeout(function() {
                    r.feed.scrollTop(0);
                    r.feed.updateMode(false);
                }, 100);
            },
            fail: function() {
                alert('Error loading articles. Please try again.');
            },
            always: function() {
                $('#filtered-feeds').removeClass('loading');
            }
        });
    }
};

// Initialize filter functionality when document is ready
$(document).ready(function() {
    r.filter.init();
}); 