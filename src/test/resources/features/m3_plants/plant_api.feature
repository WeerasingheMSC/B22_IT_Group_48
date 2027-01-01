@m3 @api
Feature: Module 3 - Admin Plant Management API

  @TC-PLANT-API-01
  Scenario: Verify Admin can retrieve the default paginated plant list with accurate low-stock flags when no filter parameters are applied
    Given an Admin bearer token is obtained for the plant admin module
    And at least 12 plants exist including stock levels 0, 4, and 5 in the plant admin module
    When the Admin sends a GET request to "/api/admin/plants" on the plant admin API
    Then the plant admin API response status should be 200
    And the plant admin API JSON boolean "success" should be true
    And the plant admin API JSON string "message" should equal "Plants retrieved successfully"
    And the plant admin API default page should return at most 10 plants sorted by name ascending with lowStock accurate for quantities 0, 4, and 5

  @TC-PLANT-API-01B @known-bug @BUG-006
  Scenario: Verify Admin plant pagination does not skip the boundary item between page 1 and page 2
    Given an Admin bearer token is obtained for the plant admin module
    And at least 12 plants exist in the plant admin module
    When the Admin compares the 11th plant from size 100 against the 1st plant on page 2 of the plant admin API
    Then the 1st plant on page 2 should match the 11th plant from the full list on the plant admin API

  @TC-PLANT-API-02
  Scenario: Verify Admin can filter plants across all child sub-categories when providing a main category ID filter
    Given an Admin bearer token is obtained for the plant admin module
    And main category "Indoor" has multiple sub-categories with plants and "Outdoor" also has plants in the plant admin module
    When the Admin filters plants by main category "Indoor" on the plant admin API
    Then the plant admin API response status should be 200
    And the plant admin API JSON boolean "success" should be true
    And the plant admin API JSON string "message" should equal "Plants retrieved successfully"
    And every plant returned on the plant admin API should belong to parent category "Indoor"

  @TC-PLANT-API-03
  Scenario: Verify Admin can retrieve a single plant's details with category hierarchy and low-stock flag when requesting an existing plant ID
    Given an Admin bearer token is obtained for the plant admin module
    And plant "Aloe Vera" is ensured with price 8.50 and quantity 4 in the plant admin module
    When the Admin requests plant "Aloe Vera" by ID on the plant admin API
    Then the plant admin API response status should be 200
    And the plant admin API JSON boolean "success" should be true
    And the plant admin API JSON string "message" should equal "Plant retrieved successfully"
    And the plant admin API single plant payload should match "Aloe Vera" with price 8.5, quantity 4, and lowStock true

  @TC-PLANT-API-04
  Scenario: Verify Client is denied access to retrieve the Admin plant list when using a Client account on the Admin plant module
    Given a Client bearer token is obtained for the plant admin module
    When the Client sends a GET request to "/api/admin/plants" on the plant admin API
    Then the plant admin API response status should be 403
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "You do not have permission to access this resource"

  @TC-PLANT-API-05
  Scenario: Verify Admin can create a new plant when providing a valid name, sub-category ID, price, and quantity
    Given an Admin bearer token is obtained for the plant admin module
    And a valid sub-category exists in the plant admin module
    When the Admin creates a unique temporary plant with price 12.5 and quantity 10 on the plant admin API
    Then the plant admin API response status should be 201
    And the plant admin API JSON boolean "success" should be true
    And the plant admin API JSON string "message" should equal "Plant created successfully"
    And the created plant on the plant admin API should persist on follow-up GET with price 12.5, quantity 10, and lowStock false

  @TC-PLANT-API-06
  Scenario: Verify Admin can create a plant when providing a price at the upper boundary of 10000.00
    Given an Admin bearer token is obtained for the plant admin module
    And a valid sub-category exists in the plant admin module
    When the Admin creates a unique temporary plant with price 10000.0 and quantity 1 on the plant admin API
    Then the plant admin API response status should be 201
    And the plant admin API JSON boolean "success" should be true
    And the plant admin API JSON string "message" should equal "Plant created successfully"
    And the created boundary plant on the plant admin API should have price 10000.0 and lowStock true

  @TC-PLANT-API-07
  Scenario: Verify Admin cannot create a plant when providing a price exceeding the maximum limit of 10000.00
    Given an Admin bearer token is obtained for the plant admin module
    And a valid sub-category exists in the plant admin module
    When the Admin attempts to create a temporary plant with price 10000.01 and quantity 1 on the plant admin API
    Then the plant admin API response status should be 400
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "Validation failed"
    And the plant admin API JSON string "errors.price" should equal "Price cannot exceed 10000.00"

  @TC-PLANT-API-08 @known-bug @BUG-005
  Scenario: Verify Admin cannot create a plant when providing a price of 0
    Given an Admin bearer token is obtained for the plant admin module
    And a valid sub-category exists in the plant admin module
    When the Admin attempts to create a temporary plant with price 0.0 and quantity 5 on the plant admin API
    Then the plant admin API response status should be 400
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "Validation failed"
    And the plant admin API JSON string "errors.price" should equal "Price must be greater than 0"

  @TC-PLANT-API-09
  Scenario: Verify Admin cannot create a plant when providing a price with more than 2 significant decimal places
    Given an Admin bearer token is obtained for the plant admin module
    And a valid sub-category exists in the plant admin module
    When the Admin attempts to create a temporary plant with price 10.505 and quantity 5 on the plant admin API
    Then the plant admin API response status should be 400
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "Validation failed"
    And the plant admin API JSON string "errors.price" should equal "Price can have at most 2 decimal places"

  @TC-PLANT-API-10
  Scenario: Verify Admin cannot create a plant and receives only the quantity error when providing a decimal quantity
    Given an Admin bearer token is obtained for the plant admin module
    And a valid sub-category exists in the plant admin module
    When the Admin sends raw plant JSON with price 5 and decimal quantity 2.5 on the plant admin API
    Then the plant admin API response status should be 400
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "Validation failed"
    And the plant admin API JSON string "errors.quantity" should equal "Quantity must be a whole number"
    And the plant admin API errors object should contain only field "quantity"

  @TC-PLANT-API-11
  Scenario: Verify Admin cannot create a plant when providing a plant name shorter than 3 characters
    Given an Admin bearer token is obtained for the plant admin module
    And a valid sub-category exists in the plant admin module
    When the Admin sends a POST request to the plant admin API with name "Ab", price 5.0, and quantity 5
    Then the plant admin API response status should be 400
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "Validation failed"
    And the plant admin API JSON string "errors.name" should equal "Plant name must be between 3 and 25 characters"

  @TC-PLANT-API-12
  Scenario: Verify Admin cannot create a plant when assigning a main category ID instead of a sub-category ID
    Given an Admin bearer token is obtained for the plant admin module
    And main category "Indoor" exists in the plant admin module
    When the Admin attempts to create a plant assigned to main category "Indoor" on the plant admin API
    Then the plant admin API response status should be 400
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "Validation failed"
    And the plant admin API JSON string "errors.categoryId" should equal "Category must be a sub-category"

  @TC-PLANT-API-13
  Scenario: Verify Admin cannot create a duplicate plant when providing an existing plant name in uppercase
    Given an Admin bearer token is obtained for the plant admin module
    And a temporary plant exists with price 12.5 and quantity 10 in the plant admin module
    When the Admin attempts to create a duplicate plant using uppercase name on the plant admin API
    Then the plant admin API response status should be 409
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "errors.name" should equal "Plant name already exists"

  @TC-PLANT-API-14
  Scenario: Verify Admin can update a plant's price and quantity with low-stock flag recalculation when providing valid update values
    Given an Admin bearer token is obtained for the plant admin module
    And a temporary plant exists with price 12.5 and quantity 10 in the plant admin module
    When the Admin updates the temporary plant to price 15.75 and quantity 4 on the plant admin API
    Then the plant admin API response status should be 200
    And the plant admin API JSON boolean "success" should be true
    And the plant admin API JSON string "message" should equal "Plant updated successfully"
    And the updated plant on the plant admin API should persist on follow-up GET with price 15.75, quantity 4, and lowStock true

  @TC-PLANT-API-15
  Scenario: Verify Admin cannot delete a plant when the plant has associated sales records
    Given an Admin bearer token is obtained for the plant admin module
    And a temporary plant with a temporary sales record exists in the plant admin module
    When the Admin sends a DELETE request for the sold temporary plant on the plant admin API
    Then the plant admin API response status should be 409
    And the plant admin API JSON boolean "success" should be false
    And the plant admin API JSON string "message" should equal "Plant cannot be deleted because it has sales records."
    And the sold temporary plant should still exist on follow-up GET on the plant admin API
