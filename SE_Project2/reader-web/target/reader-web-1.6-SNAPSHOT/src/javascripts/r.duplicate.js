/**
* Duplicate detection module.
*/
var DuplicateDetection = {
    /**
     * Initialize the duplicate detection module.
     */
    init: function() {
        // Bind event handlers
        $('#duplicate-submit-btn').on('click', DuplicateDetection.checkDuplicate);
    },
 
    /**
     * Show alert message
     */
    showAlert: function(message, type) {
        var alertDiv = $('<div>').addClass('alert alert-' + type).text(message);
        $('#duplicate-check-result').before(alertDiv);
        setTimeout(function() {
            alertDiv.fadeOut('slow', function() { $(this).remove(); });
        }, 3000);
    },
 
    /**
     * Check if two articles are duplicates.
     */
    checkDuplicate: function() {
        var article1Id = $('#article1-id').val();
        var article2Id = $('#article2-id').val();
        var resultDiv = $('#duplicate-check-result');
 
        // Log the input values
        console.log('Article 1 ID:', article1Id);
        console.log('Article 2 ID:', article2Id);
 
        if (!article1Id || !article2Id) {
            DuplicateDetection.showAlert('Please enter both article IDs', 'warning');
            return;
        }
 
        // Show loading state
        resultDiv.html('<div class="ajax-loader"></div>');
 
        // Make API call to check for duplicates
        $.ajax({
            url: '/reader-web/api/duplicate/check',
            type: 'POST',
            dataType: 'json',
            contentType: 'application/x-www-form-urlencoded',
            data: {
                articleId1: article1Id,
                articleId2: article2Id
            },
            success: function(response) {
                console.log('Duplicate check response:', response);
                var similarity = response.similarity_score;
                var isDuplicate = response.is_duplicate;
                
                var resultHtml = '<div class="duplicate-result">';
             //    resultHtml += '<p>Similarity Score: ' + (similarity * 100).toFixed(2) + '%</p>';
                resultHtml += '<p>Status: ' + (isDuplicate ? '<span class="duplicate">Duplicate</span>' : '<span class="not-duplicate">Not Duplicate</span>') + '</p>';
                resultHtml += '</div>';
                
                resultDiv.html(resultHtml);
            },
            error: function(xhr, status, error) {
                console.error('Duplicate check error:', {xhr: xhr, status: status, error: error});
                var errorMessage = 'Error checking for duplicates';
                try {
                    var response = JSON.parse(xhr.responseText);
                    if (response.message) {
                        errorMessage = response.message;
                    }
                    console.error('Error response:', response);
                } catch (e) {
                    console.error('Error parsing response:', e);
                }
                DuplicateDetection.showAlert(errorMessage, 'error');
                resultDiv.html('<div class="error-message">' + errorMessage + '</div>');
            }
        });
    }
 };
 
 // Initialize the module when the document is ready
 $(document).ready(function() {
    DuplicateDetection.init();
 }); 
 