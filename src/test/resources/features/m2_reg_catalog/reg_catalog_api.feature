@m2 @api
Feature: Module 2 - Client Registration, Category Lookup, and Public Plant Catalog API

  @TC-REG-API-01
  Scenario: Verify Guest can register a new Client account when providing valid registration details
    When a guest sends a valid registration API request with unique credentials
    Then the M2 API response status should be 201
    And the M2 API JSON boolean field "success" should be true
    And the M2 API JSON string field "message" should equal "Registration successful. Please log in."
    And the registration API response should confirm active CLIENT user in UTC without token or password

  @TC-REG-API-01B @known-bug @BUG-003
  Scenario: Verify Client registered via public registration API can authenticate via login API
    When a guest sends a valid registration API request with unique credentials
    Then the M2 API response status should be 201
    And the registration API response should confirm active CLIENT user in UTC without token or password
    When the newly registered client attempts to authenticate via the client login API
    Then the M2 API response status should be 200
    And the M2 API JSON boolean field "success" should be true
    And the M2 login API response should include a non-blank bearer token

  @TC-REG-API-02
  Scenario: Verify Guest registration assigns the Client role and ignores an elevated role field when attempting privilege escalation
    When a guest sends a registration API request with unique credentials and extra role "ADMIN"
    Then the M2 API response status should be 201
    And the M2 API JSON boolean field "success" should be true
    And the M2 API JSON string field "data.role" should equal "CLIENT"

  @TC-REG-API-03
  Scenario: Verify Guest cannot register a new account when providing an email address whose top-level domain has fewer than 2 letters
    When a guest sends a registration API request with email "kamal@example.c" and username "kamal_01"
    Then the M2 API response status should be 400
    And the M2 API JSON boolean field "success" should be false
    And the M2 API JSON string field "message" should equal "Validation failed"
    And the M2 API JSON string field "errors.email" should equal "Please enter a valid email address"

  @TC-PDET-API-04
  Scenario: Verify Guest can retrieve public plant details with category path and stock information when providing a valid plant ID
    Given the M2 catalog module ensures plant "Snake Plant" under "Indoor" > "Leafy" with price 12.50 and stock 10
    When a guest sends a GET request to the public plant details API for "Snake Plant"
    Then the M2 API response status should be 200
    And the M2 API JSON boolean field "success" should be true
    And the public plant details API payload should match "Snake Plant" under "Indoor > ", price 12.50, IN_STOCK, and hidden exact stock

  @TC-REG-API-05
  Scenario: Verify Guest cannot register a new account when providing a username containing disallowed special characters
    When a guest sends a registration API request with email "ruwan.j@example.com" and username "ruwan-01!"
    Then the M2 API response status should be 400
    And the M2 API JSON boolean field "success" should be false
    And the M2 API JSON string field "message" should equal "Validation failed"
    And the M2 API JSON string field "errors.username" should equal "Username can only contain letters, numbers and underscores"

  @TC-REG-API-06
  Scenario: Verify Guest cannot register a new account when providing an existing username with different casing
    When a guest sends a registration API request with duplicate username "USER" and a unique email
    Then the M2 API response status should be 409
    And the M2 API JSON boolean field "success" should be false
    And the M2 API JSON string field "errors.username" should equal "Username is already taken"

  @TC-REG-API-07
  Scenario: Verify Guest cannot register a new account when providing an existing email address in uppercase
    Given the M2 catalog module ensures an existing client account with email "m2.dup.api@example.com"
    When a guest sends a registration API request with a unique username and uppercase existing email
    Then the M2 API response status should be 409
    And the M2 API JSON boolean field "success" should be false
    And the M2 API JSON string field "errors.email" should equal "Email is already registered"

  @TC-M2-CAT-API-08
  Scenario: Verify Admin can retrieve sorted main categories excluding a specified ID when providing an exclude ID filter
    Given an Admin bearer token is obtained for the M2 catalog module
    And the M2 catalog module ensures main and sub-category hierarchy exists
    When the Admin queries main categories and then excludes "Indoor" in the M2 catalog module
    Then the M2 API response status should be 200
    And the M2 API JSON boolean field "success" should be true
    And the excluded main category should be absent while remaining main categories stay sorted in the M2 catalog module

  @TC-M2-CAT-API-09
  Scenario: Verify Admin can retrieve sub-categories sorted by parent name then category name ascending when loading plant category options
    Given an Admin bearer token is obtained for the M2 catalog module
    And the M2 catalog module ensures main and sub-category hierarchy exists
    When the Admin sends a GET request to the Admin sub-category lookup API
    Then the M2 API response status should be 200
    And the M2 API JSON boolean field "success" should be true
    And all M2 Admin sub-categories should have parent details and be sorted by parentName then name ascending

  @TC-M2-CAT-API-10
  Scenario: Verify Unauthenticated user is rejected from retrieving Admin sub-category options when no authentication credentials are provided
    When an unauthenticated guest sends a GET request to the Admin sub-category lookup API
    Then the M2 API response status should be 401
    And the M2 API JSON boolean field "success" should be false
    And the M2 API JSON string field "message" should equal "Authentication required"

  @TC-M2-CAT-API-11
  Scenario: Verify Guest can retrieve nested main and sub-categories when browsing public catalog category filters without authentication
    Given the M2 catalog module ensures main and sub-category hierarchy exists
    When a guest sends a GET request to the public catalog categories API
    Then the M2 API response status should be 200
    And the M2 API JSON boolean field "success" should be true
    And the public catalog categories payload should have sorted main and nested sub-categories without admin-only fields

  @TC-CTLG-API-12
  Scenario: Verify Guest can filter public catalog plants when combining a case-insensitive search term with a main category ID
    Given the M2 catalog module ensures plant "Snake Plant" under "Indoor" > "Leafy" with price 12.50 and stock 10
    When a guest searches the public catalog API with search "PLANT" and main category "Indoor"
    Then the M2 API response status should be 200
    And the M2 API JSON boolean field "success" should be true
    And every plant returned by the catalog module search should contain "plant" and start with category path "Indoor > "

  @TC-CTLG-API-13
  Scenario: Verify Guest receives accurate stock status, labels, and restricted exact quantity when viewing public plants with stock 0, 3, and 5
    Given the M2 catalog module ensures plant "Zero Fern" under "Indoor" > "Leafy" with price 12.50 and stock 0
    And the M2 catalog module ensures plant "Rose Red" under "Outdoor" > "Flowers" with price 1250.00 and stock 3
    And the M2 catalog module ensures plant "Mint Herb" under "Garden" > "Herbs" with price 10.00 and stock 5
    Then the public catalog API should report accurate stock visibility for "Zero Fern" at 0, "Rose Red" at 3, and "Mint Herb" at 5

  @TC-CTLG-API-14
  Scenario: Verify Guest catalog sorting by price descending succeeds while ignoring an invalid token when invalid credentials are sent on a public catalog query
    Given the M2 catalog module ensures at least 13 plants exist across categories
    When a guest queries the public catalog API sorted by price descending with invalid token "abc.def.ghi"
    Then the M2 API response status should be 200
    And the M2 API JSON boolean field "success" should be true
    And the public catalog API page size should be 12 and plants should be ordered by price descending

  @TC-PDET-API-15
  Scenario: Verify Guest receives a plant not found error when requesting public plant details for a nonexistent plant ID
    When a guest sends a GET request to the public plant details API for ID 99999
    Then the M2 API response status should be 404
    And the M2 API JSON boolean field "success" should be false
    And the M2 API JSON string field "message" should equal "Plant not found"
