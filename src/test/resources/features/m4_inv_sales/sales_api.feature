@m4 @api
Feature: Module 4 - Inventory and Sales Management API

  @TC-SALES-API-01
  Scenario: Verify Admin can retrieve only in-stock plants sorted by name with stock labels when both in-stock and zero-stock plants exist
    Given an Admin bearer token is obtained for the sales module
    And plant "Zero Fern" is ensured in the sales module with price 12.50 and stock 0
    And plant "Snake Plant" is ensured in the sales module with price 12.50 and stock 10
    When the Admin sends a GET request to the sales API endpoint "/api/admin/plants/in-stock"
    Then the sales API response status should be 200
    And the sales API JSON boolean "success" should be true
    And the sales API JSON message should equal "In-stock plants retrieved successfully"
    And the sales API in-stock payload should be sorted by name ascending, include "Snake Plant" with stock 10, and exclude "Zero Fern"

  @TC-SALES-API-02
  Scenario: Verify Client is denied access to retrieve Admin in-stock plants when using a Client account on the Admin sales module
    Given a Client bearer token is obtained for the sales module
    When the Client sends a GET request to the sales API endpoint "/api/admin/plants/in-stock"
    Then the sales API response status should be 403
    And the sales API JSON boolean "success" should be false
    And the sales API JSON message should equal "You do not have permission to access this resource"

  @TC-SALES-API-03
  Scenario: Verify Admin can retrieve paginated sales sorted newest first with accurate Customer labels when Admin sales and Client purchases exist
    Given an Admin bearer token is obtained for the sales module
    And at least one Admin sale and one Client purchase exist in the sales module
    When the Admin sends a GET request to the sales API endpoint "/api/admin/sales"
    Then the sales API response status should be 200
    And the sales API JSON boolean "success" should be true
    And the sales API JSON message should equal "Sales retrieved successfully"
    And the sales API list should be paginated up to 10 items sorted newest first with UTC soldDate and Admin plus Client customer labels

  @TC-SALES-API-04
  Scenario: Verify Admin can search sales case-insensitively by customer or plant name when providing a partial uppercase search query
    Given an Admin bearer token is obtained for the sales module
    And at least one Admin sale and one Client purchase exist in the sales module
    When the Admin sends a GET request to the sales API endpoint "/api/admin/sales?search=ADMIN"
    Then the sales API response status should be 200
    And the sales API JSON boolean "success" should be true
    And the sales API JSON message should equal "Sales retrieved successfully"
    And every returned sales API item should match "ADMIN" case-insensitively and exclude unrelated Client rows

  @TC-SALES-API-05
  Scenario: Verify Admin can filter sales to Client purchases only when filtering by customer type Client
    Given an Admin bearer token is obtained for the sales module
    And at least one Admin sale and one Client purchase exist in the sales module
    When the Admin sends a GET request to the sales API endpoint "/api/admin/sales?customerType=CLIENT"
    Then the sales API response status should be 200
    And the sales API JSON boolean "success" should be true
    And the sales API JSON message should equal "Sales retrieved successfully"
    And every returned sales API item should be a Client purchase without "Admin"

  @TC-SALES-API-06
  Scenario: Verify Admin can filter sales for an inclusive single Sri Lanka calendar day when start date equals end date
    Given an Admin bearer token is obtained for the sales module
    And a fresh Admin sale of "Snake Plant" is seeded today in Sri Lanka time via the sales API
    When the Admin sends a GET request to the sales API filtered for today's Sri Lanka date
    Then the sales API response status should be 200
    And the sales API JSON boolean "success" should be true
    And the sales API JSON message should equal "Sales retrieved successfully"
    And all returned sales API items should fall on today's Sri Lanka date with UTC soldDate timestamps

  @TC-SALES-API-06B @known-bug @BUG-007
  Scenario: Verify Admin can filter sales API with valid leap-year date 2024-02-29 without server error
    Given an Admin bearer token is obtained for the sales module
    When the Admin sends a GET request to the sales API endpoint "/api/admin/sales?soldFrom=2024-02-29&soldTo=2024-02-29"
    Then the sales API response status should be 200

  @TC-SALES-API-07
  Scenario: Verify Admin is rejected with a date range validation error when providing a start date later than the end date
    Given an Admin bearer token is obtained for the sales module
    When the Admin sends a GET request to the sales API endpoint "/api/admin/sales?soldFrom=2026-11-30&soldTo=2026-11-01"
    Then the sales API response status should be 400
    And the sales API JSON boolean "success" should be false
    And the sales API JSON message should equal "soldFrom must be on or before soldTo"

  @TC-SALES-API-08
  Scenario: Verify Admin sales records preserve the historical unit price and total price snapshot when a plant's price is later updated
    Given an Admin bearer token is obtained for the sales module
    And a historical Admin sale of 2 units of "Snake Plant" is created at price 10.00 and the plant price is updated to 20.00 in the sales module
    When the Admin sends a GET request to the sales API endpoint "/api/admin/sales?search=Snake"
    Then the sales API response status should be 200
    And the sales API JSON boolean "success" should be true
    And the historical sale in the sales API response should retain unitPrice 10.0 and totalPrice 20.0

  @TC-SALES-API-09
  Scenario: Verify Admin can record a plant sale and reduce plant stock when providing a valid plant ID and quantity within stock
    Given an Admin bearer token is obtained for the sales module
    And plant "Snake Plant" is ensured in the sales module with price 12.50 and stock 10 and registered for restore
    When the Admin records a sale of quantity 3 for "Snake Plant" via the sales API
    Then the sales API response status should be 201
    And the sales API JSON boolean "success" should be true
    And the sales API JSON message should equal "Sale completed successfully"
    And the created sales API payload should show plant "Snake Plant", quantity 3, customer "Admin", calculated totalPrice, and UTC soldDate
    And the sales module stock for "Snake Plant" should be 7

  @TC-SALES-API-10
  Scenario: Verify Admin cannot record a sale and stock remains unchanged when requesting a quantity exceeding available stock
    Given an Admin bearer token is obtained for the sales module
    And plant "Snake Plant" is ensured in the sales module with price 12.50 and stock 7 and registered for restore
    When the Admin attempts to record a sale of quantity 8 for "Snake Plant" via the sales API
    Then the sales API response status should be 400
    And the sales API JSON boolean "success" should be false
    And the sales API over-stock error message should be "Only 7 items available in stock"
    And the sales module stock for "Snake Plant" should be 7

  @TC-SALES-API-11
  Scenario: Verify Admin cannot record a sale when providing a quantity of 0
    Given an Admin bearer token is obtained for the sales module
    And plant "Snake Plant" is ensured in the sales module with price 12.50 and stock 10
    When the Admin attempts to record a sale of quantity 0 for "Snake Plant" via the sales API
    Then the sales API response status should be 400
    And the sales API JSON boolean "success" should be false
    And the sales API JSON message should equal "Validation failed"
    And the sales API JSON field "errors.quantity" should equal "Quantity must be greater than 0"

  @TC-SALES-API-12
  Scenario: Verify Admin cannot record a sale and receives an out-of-stock conflict error when the target plant has 0 stock
    Given an Admin bearer token is obtained for the sales module
    And plant "Zero Fern" is ensured in the sales module with price 12.50 and stock 0
    When the Admin attempts to record a sale of quantity 1 for "Zero Fern" via the sales API
    Then the sales API response status should be 409
    And the sales API JSON boolean "success" should be false
    And the sales API JSON message should equal "This plant is out of stock"
    And the sales module stock for "Zero Fern" should be 0

  @TC-SALES-API-13
  Scenario: Verify Admin cannot record a sale when providing a nonexistent plant ID
    Given an Admin bearer token is obtained for the sales module
    When the Admin attempts to record a sale for nonexistent plantId 99999 and quantity 1 via the sales API
    Then the sales API response status should be 400
    And the sales API JSON boolean "success" should be false
    And the sales API JSON field "errors.plantId" should equal "Plant not found"

  @TC-SALES-API-14
  Scenario: Verify Admin can delete an existing sale and restore the sold quantity to plant stock when deleting a valid sale ID
    Given an Admin bearer token is obtained for the sales module
    And plant "Snake Plant" is ensured in the sales module with price 12.50 and stock 10 and registered for restore
    And an Admin sale of 3 units of "Snake Plant" is created via the sales API
    When the Admin deletes the created sale via the sales API
    Then the sales API response status should be 200
    And the sales API JSON boolean "success" should be true
    And the sales API JSON message should equal "Sale deleted successfully"
    And the sales module stock for "Snake Plant" should be 10
    And the deleted sale should no longer appear in the sales API list

  @TC-SALES-API-15
  Scenario: Verify Admin receives a sale not found error when attempting to delete a nonexistent sale ID
    Given an Admin bearer token is obtained for the sales module
    When the Admin sends a DELETE request to the sales API endpoint "/api/admin/sales/99999"
    Then the sales API response status should be 404
    And the sales API JSON boolean "success" should be false
    And the sales API JSON message should equal "Sale not found"
