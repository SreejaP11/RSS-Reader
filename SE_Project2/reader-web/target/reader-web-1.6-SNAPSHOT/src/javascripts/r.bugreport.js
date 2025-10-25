/**
 * Bug report module.
 */
r.bugreport = {
    /**
     * Submit a bug report.
     */
    submit: function(description) {
        console.log("Submitting bug report:", description);
        console.log("URL:", r.util.url.bugreport);
        console.log("User info:", r.user.userInfo);
        console.log("Is authenticated:", r.user.isAuthenticated());
        console.log("User ID:", r.user.userInfo ? r.user.userInfo.id : 'No user ID');
        
        if (!r.user.userInfo || !r.user.isAuthenticated()) {
            console.error("User is not authenticated!");
            $().toastmessage('showErrorToast', "Please log in to submit bug reports");
            return;
        }
        
        // Use plain XHR to ensure cookies are sent properly
        var xhr = new XMLHttpRequest();
        xhr.open('POST', r.util.url.bugreport, true);
        xhr.setRequestHeader('Content-Type', 'application/x-www-form-urlencoded');
        xhr.withCredentials = true; // Important: send cookies with the request
        
        xhr.onload = function() {
            console.log("XHR status:", xhr.status);
            console.log("XHR response:", xhr.responseText);
            
            if (xhr.status >= 200 && xhr.status < 300) {
                // Success
                console.log("Bug report submitted successfully");
                $().toastmessage('showSuccessToast', $.t('bugreport.submit.success'));
                r.bugreport.list(); // Refresh the list after submission
            } else {
                // Failed with POST, try PUT
                console.error("Error submitting bug report with POST, trying PUT");
                
                var xhrPut = new XMLHttpRequest();
                xhrPut.open('PUT', r.util.url.bugreport, true);
                xhrPut.setRequestHeader('Content-Type', 'application/x-www-form-urlencoded');
                xhrPut.withCredentials = true;
                
                xhrPut.onload = function() {
                    console.log("PUT XHR status:", xhrPut.status);
                    console.log("PUT XHR response:", xhrPut.responseText);
                    
                    if (xhrPut.status >= 200 && xhrPut.status < 300) {
                        // Success with PUT
                        console.log("Bug report submitted successfully with PUT");
                        $().toastmessage('showSuccessToast', $.t('bugreport.submit.success'));
                        r.bugreport.list(); // Refresh the list after submission
                    } else {
                        // Both failed, show error
                        console.error("All attempts to submit bug report failed");
                        $().toastmessage('showErrorToast', $.t('bugreport.submit.error'));
                    }
                };
                
                xhrPut.onerror = function() {
                    console.error("Network error during PUT submission");
                    $().toastmessage('showErrorToast', $.t('bugreport.submit.error'));
                };
                
                xhrPut.send('description=' + encodeURIComponent(description));
            }
        };
        
        xhr.onerror = function() {
            console.error("Network error during POST submission");
            $().toastmessage('showErrorToast', $.t('bugreport.submit.error'));
        };
        
        xhr.send('description=' + encodeURIComponent(description));
    },

    /**
     * Delete a bug report.
     */
    remove: function(id) {
        console.log("Attempting to delete bug report ID:", id);
        console.log("User is admin:", r.user.hasBaseFunction('ADMIN'));
        
        // Use XMLHttpRequest for better error reporting
        var xhr = new XMLHttpRequest();
        xhr.open('DELETE', r.util.url.bugreport + '/' + id, true);
        xhr.withCredentials = true; // Important: send cookies with the request
        
        xhr.onload = function() {
            console.log("Delete XHR status:", xhr.status);
            console.log("Delete XHR response:", xhr.responseText);
            
            if (xhr.status >= 200 && xhr.status < 300) {
                // Success
                console.log("Bug report deleted successfully");
                $().toastmessage('showSuccessToast', $.t('bugreport.delete.success'));
                r.bugreport.list(); // Refresh the list after deletion
            } else {
                // Failed
                console.error("Error deleting bug report:", xhr.status, xhr.responseText);
                var errorMessage = "Error deleting bug report";
                try {
                    var errorObj = JSON.parse(xhr.responseText);
                    if (errorObj && errorObj.message) {
                        errorMessage = errorObj.message;
                    }
                } catch(e) {
                    // Use default error message if parsing fails
                }
                $().toastmessage('showErrorToast', errorMessage);
            }
        };
        
        xhr.onerror = function() {
            console.error("Network error during deletion");
            $().toastmessage('showErrorToast', 'Network error while deleting bug report');
        };
        
        xhr.send();
    },

    /**
     * Resolve a bug report (admin only).
     */
    resolve: function(id) {
        r.util.ajax({
            type: 'POST',
            url: r.util.url.bugreport + '/' + id + '/resolve',
            done: function(data) {
                $().toastmessage('showSuccessToast', $.t('bugreport.resolve.success'));
                r.bugreport.list(); // Refresh the list after resolution
            },
            fail: function(jqxhr) {
                console.error("Error resolving bug report:", jqxhr);
                $().toastmessage('showErrorToast', 'Error resolving bug report');
            }
        });
    },

    /**
     * List bug reports.
     */
    list: function() {
        console.log("Fetching bug reports");
        
        r.util.ajax({
            type: 'GET',
            url: r.util.url.bugreport,
            done: function(data) {
                console.log("Bug reports fetched successfully:", data);
                
                // Clear the bug reports list
                var $bugReportsList = $('#bug-reports-list');
                $bugReportsList.empty();
                
                if (!data.bug_reports || data.bug_reports.length === 0) {
                    // Create empty state element
                    $('<div>')
                        .addClass('empty-list')
                        .text('No bug reports found')
                        .appendTo($bugReportsList);
                } else {
                    // Sort bug reports: newest first and resolved at the end
                    var activeReports = [];
                    var resolvedReports = [];
                    
                    // Separate active and resolved reports
                    data.bug_reports.forEach(function(report) {
                        if (report.resolved) {
                            resolvedReports.push(report);
                        } else {
                            activeReports.push(report);
                        }
                    });
                    
                    // Sort active reports by timestamp (newest first)
                    activeReports.sort(function(a, b) {
                        return b.timestamp - a.timestamp;
                    });
                    
                    // Sort resolved reports by timestamp (newest first)
                    resolvedReports.sort(function(a, b) {
                        return b.timestamp - a.timestamp;
                    });
                    
                    // Active reports section
                    if (activeReports.length > 0) {
                        // Create section heading
                        $('<h3>')
                            .text('Active Bug Reports')
                            .appendTo($bugReportsList);
                        
                        // Create active bug reports
                        activeReports.forEach(function(report) {
                            var $reportItem = $('<div>')
                                .addClass('bug-report')
                                .attr('data-id', report.id)
                                .appendTo($bugReportsList);
                            
                            $('<div>')
                                .addClass('description')
                                .text(report.description || 'No description available')
                                .appendTo($reportItem);
                            
                            $('<div>')
                                .addClass('timestamp')
                                .text(moment(report.timestamp).fromNow())
                                .appendTo($reportItem);
                            
                            var $actions = $('<div>')
                                .addClass('actions')
                                .appendTo($reportItem);
                            
                            // Add resolve button for admins
                            if (r.user.hasBaseFunction('ADMIN')) {
                                $('<button>')
                                    .addClass('resolve-button')
                                    .text('Resolve')
                                    .appendTo($actions);
                            }
                            
                            // Add delete button
                            $('<button>')
                                .addClass('delete-button')
                                .text('Delete')
                                .appendTo($actions);
                        });
                    }
                    
                    // Resolved reports section
                    if (resolvedReports.length > 0) {
                        // Create section heading
                        $('<h3>')
                            .text('Resolved Bug Reports')
                            .appendTo($bugReportsList);
                        
                        // Create resolved bug reports
                        resolvedReports.forEach(function(report) {
                            var $reportItem = $('<div>')
                                .addClass('bug-report resolved')
                                .attr('data-id', report.id)
                                .appendTo($bugReportsList);
                            
                            $('<div>')
                                .addClass('description')
                                .text(report.description || 'No description available')
                                .appendTo($reportItem);
                            
                            $('<div>')
                                .addClass('timestamp')
                                .text(moment(report.timestamp).fromNow())
                                .appendTo($reportItem);
                            
                            var $actions = $('<div>')
                                .addClass('actions')
                                .appendTo($reportItem);
                            
                            // Add resolved label
                            $('<span>')
                                .addClass('resolved-label')
                                .text('Resolved')
                                .appendTo($actions);
                            
                            // Add delete button
                            $('<button>')
                                .addClass('delete-button')
                                .text('Delete')
                                .appendTo($actions);
                        });
                    }
                    
                    // Bind event handlers
                    $('.bug-report .resolve-button').click(function() {
                        var id = $(this).closest('.bug-report').data('id');
                        r.bugreport.resolve(id);
                    });

                    $('.bug-report .delete-button').click(function() {
                        var id = $(this).closest('.bug-report').data('id');
                        r.bugreport.remove(id);
                    });
                }
            },
            fail: function(jqxhr) {
                console.error("Error fetching bug reports:", jqxhr);
                $('#bug-reports-list').empty().append(
                    $('<div>')
                        .addClass('error')
                        .text('Error loading bug reports')
                );
            }
        });
    },
    
    /**
     * Initialize bug report module.
     */
    init: function() {
        console.log("Initializing bug report module");
        console.log("User info:", r.user.userInfo);
        console.log("Is authenticated:", r.user.isAuthenticated());
        
        if (r.user.userInfo) {
            console.log("User ID:", r.user.userInfo.id);
            console.log("User base functions:", r.user.userInfo.base_functions);
            console.log("User anonymous status:", r.user.userInfo.anonymous);
        } else {
            console.log("No user info available!");
        }
        
        // Only load bug reports if user is authenticated
        if (r.user.isAuthenticated()) {
            r.bugreport.list();
        } else {
            console.log("User not authenticated, skipping bug report list");
            $('#bug-reports-list').html('<div class="error">Please log in to view bug reports</div>');
        }
        
        // Debug form elements
        console.log("Bug report form exists:", $('#bug-report-form').length > 0);
        console.log("Bug description textarea exists:", $('#bug-description').length > 0);
        console.log("Submit button exists:", $('#bug-submit-button').length > 0);
        
        // Remove any existing handlers to prevent duplicates
        $('#bug-report-form').off('submit');
        $('#bug-submit-button').off('click');
        
        // Initialize bug report submission - try both form submit and button click
        $('#bug-report-form').on('submit', function(e) {
            console.log("Form submit event triggered");
            console.log("Current user info:", r.user.userInfo);
            console.log("Is authenticated at submit:", r.user.isAuthenticated());
            
            e.preventDefault(); // Prevent default form submission
            e.stopPropagation(); // Prevent event propagation
            
            // Force reload user info to ensure fresh authentication state
            r.util.ajax({
                url: r.util.url.user_info,
                type: 'GET',
                done: function(userData) {
                    console.log("Updated user info from form submit:", userData);
                    r.user.userInfo = userData;
                    
                    if (!r.user.isAuthenticated()) {
                        console.log("User not authenticated after refresh, cannot submit bug report");
                        $().toastmessage('showErrorToast', "Please log in to submit bug reports");
                        return;
                    }
                    
                    console.log("Bug report form submitted");
                    var description = $('#bug-description').val();
                    console.log("Description:", description);
                    
                    if (description.trim() === '') {
                        $().toastmessage('showErrorToast', $.t('settings.bugreport.error.empty'));
                        return;
                    }
                    
                    r.bugreport.submit(description);
                    $('#bug-description').val(''); // Clear the textarea after submission
                },
                fail: function(jqxhr) {
                    console.error("Failed to refresh user info:", jqxhr);
                    $().toastmessage('showErrorToast', "Failed to verify authentication. Please refresh the page and try again.");
                }
            });
            
            return false;
        });
        
        // Also bind to button click as a fallback
        $('#bug-submit-button').on('click', function(e) {
            console.log("Submit button clicked");
            console.log("Current user info:", r.user.userInfo);
            console.log("Is authenticated at click:", r.user.isAuthenticated());
            
            e.preventDefault();
            e.stopPropagation(); // Prevent event propagation
            
            // Force reload user info to ensure fresh authentication state
            r.util.ajax({
                url: r.util.url.user_info,
                type: 'GET',
                done: function(userData) {
                    console.log("Updated user info:", userData);
                    r.user.userInfo = userData;
                    
                    if (!r.user.isAuthenticated()) {
                        console.log("User not authenticated after refresh, cannot submit bug report");
                        $().toastmessage('showErrorToast', "Please log in to submit bug reports");
                        return;
                    }
                    
                    var description = $('#bug-description').val();
                    console.log("Description from button click:", description);
                    
                    if (description.trim() === '') {
                        $().toastmessage('showErrorToast', $.t('settings.bugreport.error.empty'));
                        return;
                    }
                    
                    r.bugreport.submit(description);
                    $('#bug-description').val(''); // Clear the textarea after submission
                },
                fail: function(jqxhr) {
                    console.error("Failed to refresh user info:", jqxhr);
                    $().toastmessage('showErrorToast', "Failed to verify authentication. Please refresh the page and try again.");
                }
            });
            
            return false;
        });
    }
}; 