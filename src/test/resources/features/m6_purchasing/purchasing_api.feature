@m6 @api
Feature: Module 6 - Client Purchasing and Account Information API

  @TC-PURCH-API-01
  Scenario: Verify Client can retrieve buy-now plant details including exact stock and out-of-stock false flag when the plant is in stock
    Given a Client bearer token is obtained for the default client
    And plant "Snake Plant" is ensured with price 12.50 and stock 10
    When the Client sends a GET request to the buy-info endpoint for "Snake Plant"
    Then the API response status should be 200
    And the JSON boolean field "success" should be true
    And the buy-info payload should show plantName "Snake Plant", unitPrice 12.5, availableStock 10, and outOfStock false

  @TC-PURCH-API-02
  Scenario: Verify Client receives zero stock and an out-of-stock true flag on plant buy details when the target plant has 0 stock
    Given a Client bearer token is obtained for the default client
    And plant "Zero Fern" is ensured with price 12.50 and stock 0
    When the Client sends a GET request to the buy-info endpoint for "Zero Fern"
    Then the API response status should be 200
    And the JSON boolean field "success" should be true
    And the buy-info payload should show availableStock 0 and outOfStock true

  @TC-PURCH-API-03
  Scenario: Verify Client receives a plant not found error on plant buy details when requesting a nonexistent plant ID
    Given a Client bearer token is obtained for the default client
    When the Client sends a GET request to "/api/client/plants/99999/buy-info"
    Then the API response status should be 404
    And the JSON boolean field "success" should be false
    And the JSON string field "message" should equal "Plant not found"

  @TC-PURCH-API-04
  Scenario: Verify Admin is denied access to retrieve Client buy details when using an Admin account on the Client purchasing module
    Given an Admin bearer token is obtained
    And plant "Snake Plant" is ensured with price 12.50 and stock 10
    When the Admin sends a GET request to the buy-info endpoint for "Snake Plant"
    Then the API response status should be 403
    And the JSON boolean field "success" should be false
    And the JSON string field "message" should equal "You do not have permission to access this resource"

  @TC-PURCH-API-05 @known-bug @BUG-011
  Scenario: Verify Client can complete a plant purchase and reduce available stock when submitting a valid plant ID and quantity within stock
    Given a Client bearer token is obtained for the default client
    And plant "Snake Plant" is ensured with price 12.50 and stock 10 and registered for restore
    When the Client purchases quantity 2 of "Snake Plant" via API
    Then the API response status should be 201
    And the JSON boolean field "success" should be true
    And the JSON string field "message" should equal "Purchase completed successfully."
    And the created purchase data should match plant "Snake Plant", quantity 2, unitPrice 12.5, totalPrice 25.0, and UTC purchaseDate
    And the Admin sales API should include a sale for "Snake Plant" with quantity 2 and customer "user"
    And the buy-info endpoint for "Snake Plant" should report availableStock 8

  @TC-PURCH-API-06
  Scenario: Verify Client cannot complete a purchase and stock remains unchanged when requesting a quantity exceeding available stock
    Given a Client bearer token is obtained for the default client
    And plant "Snake Plant" is ensured with price 12.50 and stock 8 and registered for restore
    When the Client attempts to purchase quantity 9 of "Snake Plant" via API
    Then the API response status should be 400
    And the JSON boolean field "success" should be false
    And the over-stock error message should be "Only 8 items available in stock"
    And the buy-info endpoint for "Snake Plant" should report availableStock 8

  @TC-PURCH-API-07
  Scenario: Verify Client cannot complete a purchase when providing a quantity of 0
    Given a Client bearer token is obtained for the default client
    And plant "Snake Plant" is ensured with price 12.50 and stock 10
    When the Client attempts to purchase quantity 0 of "Snake Plant" via API
    Then the API response status should be 400
    And the JSON boolean field "success" should be false
    And the JSON string field "message" should equal "Validation failed"
    And the JSON field "errors.quantity" should equal "Quantity must be greater than 0"

  @TC-PURCH-API-08
  Scenario: Verify Client cannot complete a purchase and receives only the quantity validation error when providing a decimal quantity
    Given a Client bearer token is obtained for the default client
    And plant "Snake Plant" is ensured with price 12.50 and stock 10
    When the Client sends raw purchase JSON with decimal quantity 1.5 for "Snake Plant"
    Then the API response status should be 400
    And the JSON boolean field "success" should be false
    And the JSON field "errors.quantity" should equal "Quantity must be a whole number"
    And the JSON errors object should contain only field "quantity"

  @TC-PURCH-API-09
  Scenario: Verify Client can complete a purchase when providing plant ID and quantity as valid numeric strings
    Given a Client bearer token is obtained for the default client
    And plant "Snake Plant" is ensured with price 12.50 and stock 10 and registered for restore
    When the Client sends raw purchase JSON with string plantId and string quantity "1" for "Snake Plant"
    Then the API response status should be 201
    And the JSON boolean field "success" should be true
    And the JSON string field "message" should equal "Purchase completed successfully."
    And the created purchase data should match plant "Snake Plant", quantity 1, unitPrice 12.5, totalPrice 12.5, and UTC purchaseDate

  @TC-PURCH-API-10
  Scenario: Verify Client cannot complete a purchase and receives an out-of-stock conflict error when the requested plant has 0 stock
    Given a Client bearer token is obtained for the default client
    And plant "Zero Fern" is ensured with price 12.50 and stock 0
    When the Client attempts to purchase quantity 1 of "Zero Fern" via API
    Then the API response status should be 409
    And the JSON boolean field "success" should be false
    And the JSON string field "message" should equal "This plant is out of stock"

  @TC-PURCH-API-11
  Scenario: Verify Client cannot complete a purchase when providing a nonexistent plant ID
    Given a Client bearer token is obtained for the default client
    When the Client sends a POST purchase request for nonexistent plantId 99999 and quantity 1
    Then the API response status should be 400
    And the JSON boolean field "success" should be false
    And the JSON field "errors.plantId" should equal "Plant not found"

  @TC-PURCH-API-12 @known-bug
  Scenario: Verify Client can retrieve only their own purchases when multiple Clients have purchase records
    Given a Client bearer token is obtained for the default client
    And a peer Client "peer_m6" with email "peer_m6@example.com" is registered and logged in
    And plant "Snake Plant" is ensured with price 12.50 and stock 10 and registered for restore
    And plant "Rose Red" is ensured with price 1250.00 and stock 3 and registered for restore
    And the default client purchases quantity 2 of "Snake Plant" and peer "peer_m6" purchases quantity 1 of "Rose Red"
    When the default client requests their purchases via GET "/api/client/purchases?size=100"
    Then the API response status should be 200
    And the JSON boolean field "success" should be true
    And the JSON string field "message" should equal "Purchases retrieved successfully"
    And the default client purchases should contain their own purchase and exclude the peer purchase
    And peer "peer_m6" purchases should contain the peer purchase and exclude the default client purchase

  @TC-PURCH-API-13
  Scenario: Verify Client can retrieve purchases paginated at 10 per page and sorted newest first when 12 or more purchases exist
    Given a Client bearer token is obtained for the default client
    And plant "Snake Plant" is ensured with price 12.50 and stock 10 and registered for restore
    And the default client has at least 12 purchase records for "Snake Plant"
    When the Client sends a GET request to "/api/client/purchases"
    Then the API response status should be 200
    And the paginated purchase response should contain 10 items sorted by purchaseDate descending with UTC timestamps
    When the Client sends a GET request to "/api/client/purchases?page=2"
    Then the API response status should be 200
    And the paginated purchase response should contain at least 2 items

  @TC-PURCH-API-14
  Scenario: Verify Unauthenticated user is rejected from retrieving Client purchases when no authentication credentials are provided
    When an unauthenticated guest sends a GET request to "/api/client/purchases"
    Then the API response status should be 401
    And the JSON boolean field "success" should be false
    And the JSON string field "message" should equal "Authentication required"

  @TC-PURCH-API-15
  Scenario: Verify Client can retrieve their own profile details in UTC without password exposure when authenticated as a Client
    Given a Client bearer token is obtained for the default client
    When the Client sends a GET request to "/api/client/me"
    Then the API response status should be 200
    And the JSON boolean field "success" should be true
    And the JSON string field "message" should equal "Account details retrieved successfully"
    And the client profile payload should match default client details in UTC without password fields
