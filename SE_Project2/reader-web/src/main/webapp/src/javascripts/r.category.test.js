// Category API Testing Module
var r = r || {};
r.categoryTest = {
    init: function() {
        // List Categories
        $('#list-categories-btn').click(function() {
            $.ajax({
                url: '../api/category',
                method: 'GET',
                success: function(response) {
                    $('#categories-list-result').html(JSON.stringify(response, null, 2));
                },
                error: function(xhr) {
                    $('#categories-list-result').html('Error: ' + xhr.responseText);
                }
            });
        });

        // Create Category
        $('#create-category-btn').click(function() {
            var data = {
                name: $('#new-category-name').val(),
                parent_id: $('#new-category-parent-id').val() || null
            };

            $.ajax({
                url: '../api/category',
                method: 'PUT',
                data: data,
                success: function(response) {
                    $('#create-category-result').html(JSON.stringify(response, null, 2));
                },
                error: function(xhr) {
                    $('#create-category-result').html('Error: ' + xhr.responseText);
                }
            });
        });

        // Delete Category
        $('#delete-category-btn').click(function() {
            var categoryId = $('#delete-category-id').val();
            if (!categoryId) {
                $('#delete-category-result').html('Error: Please enter a category ID');
                return;
            }

            $.ajax({
                url: '../api/category/' + categoryId,
                method: 'DELETE',
                success: function(response) {
                    $('#delete-category-result').html(JSON.stringify(response, null, 2));
                },
                error: function(xhr) {
                    $('#delete-category-result').html('Error: ' + xhr.responseText);
                }
            });
        });

        // Mark Category as Read
        $('#mark-read-category-btn').click(function() {
            var categoryId = $('#mark-read-category-id').val();
            if (!categoryId) {
                $('#mark-read-category-result').html('Error: Please enter a category ID');
                return;
            }

            $.ajax({
                url: '../api/category/' + categoryId + '/read',
                method: 'POST',
                success: function(response) {
                    $('#mark-read-category-result').html(JSON.stringify(response, null, 2));
                },
                error: function(xhr) {
                    $('#mark-read-category-result').html('Error: ' + xhr.responseText);
                }
            });
        });

        // Update Category
        $('#update-category-btn').click(function() {
            var categoryId = $('#update-category-id').val();
            if (!categoryId) {
                $('#update-category-result').html('Error: Please enter a category ID');
                return;
            }

            var data = {
                name: $('#update-category-name').val(),
                order: $('#update-category-order').val(),
                folded: $('#update-category-folded').is(':checked')
            };

            $.ajax({
                url: '../api/category/' + categoryId,
                method: 'POST',
                data: data,
                success: function(response) {
                    $('#update-category-result').html(JSON.stringify(response, null, 2));
                },
                error: function(xhr) {
                    $('#update-category-result').html('Error: ' + xhr.responseText);
                }
            });
        });
    }
};

// Initialize when document is ready
$(document).ready(function() {
    r.categoryTest.init();
}); 