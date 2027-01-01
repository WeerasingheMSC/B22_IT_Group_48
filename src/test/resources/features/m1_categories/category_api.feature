@m1 @api
Feature: Module 1 - Admin Category Management API

  @TC-CAT-API-01
  Scenario: Verify Admin can retrieve the default paginated category list sorted by ID ascending when no filter parameters are applied
    Given an Admin bearer token is obtained for the category module
    And at least 12 categories exist in the category module
    When the Admin sends a GET request to "/api/admin/categories" on the category API
    Then the category API response status should be 200
    And the category API JSON boolean "success" should be true
    And the category API JSON string "message" should equal "Categories retrieved successfully"
    And the category API default page should return 10 items sorted by id ascending with required fields

  @TC-CAT-API-02
  Scenario: Verify Admin can search categories case-insensitively when a mixed-case partial search term is provided
    Given an Admin bearer token is obtained for the category module
    And main category "Indoor" exists in the category module
    When the Admin sends a GET request to "/api/admin/categories?search=iNdO" on the category API
    Then the category API response status should be 200
    And the category API JSON boolean "success" should be true
    And the category API JSON string "message" should equal "Categories retrieved successfully"
    And every item in the category API search result should match "indo" case-insensitively and include "Indoor"

  @TC-CAT-API-03
  Scenario: Verify Admin can filter direct sub-categories when a valid main category parent ID parameter is provided
    Given an Admin bearer token is obtained for the category module
    And main category "Indoor" has at least 2 sub-categories and "Outdoor" also has sub-categories in the category module
    When the Admin requests direct sub-categories of "Indoor" on the category API
    Then the category API response status should be 200
    And the category API JSON boolean "success" should be true
    And the category API JSON string "message" should equal "Categories retrieved successfully"
    And every category returned on the category API should have parent "Indoor" and exclude main or other-parent categories

  @TC-CAT-API-04
  Scenario: Verify Admin can sort categories by parent name descending with main categories placed last when sorting by parent descending
    Given an Admin bearer token is obtained for the category module
    And main categories and sub-categories under at least two different parents exist in the category module
    When the Admin sends a GET request to "/api/admin/categories?sortBy=parent&sortDir=desc&size=100" on the category API
    Then the category API response status should be 200
    And the category API JSON boolean "success" should be true
    And the category API JSON string "message" should equal "Categories retrieved successfully"
    And the category API list should place sub-categories sorted by parentName descending before main categories

  @TC-CAT-API-05
  Scenario: Verify Admin is rejected with a size limit validation error when requesting a page size exceeding 100
    Given an Admin bearer token is obtained for the category module
    When the Admin sends a GET request to "/api/admin/categories?size=101" on the category API
    Then the category API response status should be 400
    And the category API JSON boolean "success" should be false
    And the category API JSON string "message" should equal "Size must be between 1 and 100"

  @TC-CAT-API-06
  Scenario: Verify Admin can create a main category when providing a valid category name with no parent ID
    Given an Admin bearer token is obtained for the category module
    When the Admin creates a unique temporary main category via the category API
    Then the category API response status should be 201
    And the category API JSON boolean "success" should be true
    And the category API JSON string "message" should equal "Category created successfully"
    And the created main category on the category API should persist on follow-up GET with null parent

  @TC-CAT-API-07
  Scenario: Verify Admin can create a sub-category when providing a valid category name and an existing main category parent ID
    Given an Admin bearer token is obtained for the category module
    And main category "Indoor" exists in the category module
    When the Admin creates a unique temporary sub-category under "Indoor" via the category API
    Then the category API response status should be 201
    And the category API JSON boolean "success" should be true
    And the category API JSON string "message" should equal "Category created successfully"
    And the created sub-category on the category API should have parent "Indoor"

  @TC-CAT-API-08
  Scenario: Verify Admin cannot create a category when providing a category name exceeding 10 characters
    Given an Admin bearer token is obtained for the category module
    When the Admin sends a POST request to the category API with name "Elevenchars" and null parent
    Then the category API response status should be 400
    And the category API JSON boolean "success" should be false
    And the category API JSON string "message" should equal "Validation failed"
    And the category API JSON string "errors.name" should equal "Category name must be between 3 and 10 characters"

  @TC-CAT-API-09
  Scenario: Verify Admin cannot create a duplicate category when providing an existing name with different casing under the same parent
    Given an Admin bearer token is obtained for the category module
    And a temporary sub-category exists under "Indoor" in the category module
    When the Admin creates a duplicate sub-category using uppercase name under "Indoor" on the category API
    Then the category API response status should be 409
    And the category API JSON boolean "success" should be false
    And the category API JSON string "errors.name" should equal "Category name already exists"

  @TC-CAT-API-10
  Scenario: Verify Admin cannot create a category when referencing a sub-category as the parent category
    Given an Admin bearer token is obtained for the category module
    And a sub-category exists in the category module
    When the Admin creates category "Mini" referencing the sub-category as parent on the category API
    Then the category API response status should be 400
    And the category API JSON boolean "success" should be false
    And the category API JSON string "message" should equal "Validation failed"
    And the category API JSON string "errors.parentId" should equal "Parent category must be a main category"

  @TC-CAT-API-11
  Scenario: Verify Admin cannot update a category when assigning the category's own ID as its parent
    Given an Admin bearer token is obtained for the category module
    And a temporary main category is created in the category module
    When the Admin updates the temporary category with its own ID as parent on the category API
    Then the category API response status should be 400
    And the category API JSON boolean "success" should be false
    And the category API JSON string "message" should equal "Validation failed"
    And the category API JSON string "errors.parentId" should equal "A category cannot be its own parent"

  @TC-CAT-API-12
  Scenario: Verify Admin can rename an existing category when providing a valid name and parent ID
    Given an Admin bearer token is obtained for the category module
    And a temporary main category is created in the category module
    When the Admin renames the temporary category to a new unique valid name on the category API
    Then the category API response status should be 200
    And the category API JSON boolean "success" should be true
    And the category API JSON string "message" should equal "Category updated successfully"
    And the renamed category on the category API should persist on follow-up GET with null parent

  @TC-CAT-API-13
  Scenario: Verify Admin cannot delete a main category when the category still has child sub-categories
    Given an Admin bearer token is obtained for the category module
    And a dedicated temporary main category with exactly 2 temporary sub-categories exists in the category module
    When the Admin sends a DELETE request for the temporary parent category on the category API
    Then the category API response status should be 409
    And the category API JSON boolean "success" should be false
    And the category API JSON string "message" should equal "Category cannot be deleted because it has 2 sub-categories."
    And the temporary parent category should still exist on follow-up GET in the category API

  @TC-CAT-API-14
  Scenario: Verify Admin receives a category not found error when requesting details for a nonexistent category ID
    Given an Admin bearer token is obtained for the category module
    When the Admin sends a GET request to "/api/admin/categories/99999" on the category API
    Then the category API response status should be 404
    And the category API JSON boolean "success" should be false
    And the category API JSON string "message" should equal "Category not found"

  @TC-CAT-API-15
  Scenario: Verify Client is denied access to create a category when using a Client account on the Admin category module
    Given a Client bearer token is obtained for the category module
    When the Client attempts to create category "Hacked" on the category API
    Then the category API response status should be 403
    And the category API JSON boolean "success" should be false
    And the category API JSON string "message" should equal "You do not have permission to access this resource"
