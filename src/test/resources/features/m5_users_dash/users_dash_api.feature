@m5 @api
Feature: Module 5 - User Administration, Dashboard and Health API

  @TC-DASH-API-01
  Scenario: Verify Admin can retrieve only Client accounts sorted newest first by registration date when Client and Admin accounts exist
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" exists as ACTIVE in the user admin module
    When the Admin sends a GET request to "/api/admin/users" on the user admin API
    Then the user admin API response status should be 200
    And the user admin API JSON boolean "success" should be true
    And the user admin API JSON string "message" should equal "Users retrieved successfully"
    And the user admin API list should contain only CLIENT accounts sorted by registeredAt descending with UTC timestamps

  @TC-DASH-API-02
  Scenario: Verify Admin can search Client accounts case-insensitively by username or email when providing partial search queries
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" exists as ACTIVE in the user admin module
    When the Admin sends a GET request to "/api/admin/users?search=EXAMPLE.COM" on the user admin API
    Then the user admin API response status should be 200
    And the user admin API search results should match "example.com" in username or email including "m5user_01"
    When the Admin sends a GET request to "/api/admin/users?search=M5USER" on the user admin API
    Then the user admin API response status should be 200
    And the user admin API search results should match "m5user" in username or email including "m5user_01"

  @TC-DASH-API-03
  Scenario: Verify Admin can filter Client accounts by inactive status when filtering users by status INACTIVE
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" is set to INACTIVE with cleanup restore in the user admin module
    When the Admin sends a GET request to "/api/admin/users?status=INACTIVE" on the user admin API
    Then the user admin API response status should be 200
    And the user admin API JSON boolean "success" should be true
    And the user admin API JSON string "message" should equal "Users retrieved successfully"
    And every user returned by the user admin API should have status "INACTIVE" and include "m5user_01"

  @TC-DASH-API-04
  Scenario: Verify Admin is rejected with a status validation error when filtering users by an unsupported status value
    Given an Admin bearer token is obtained for the user admin module
    When the Admin sends a GET request to "/api/admin/users?status=BLOCKED" on the user admin API
    Then the user admin API response status should be 400
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should contain "Invalid value for parameter 'status'"

  @TC-DASH-API-05
  Scenario: Verify Client is denied access to retrieve the Admin user list when using a Client account on the Admin user module
    Given a Client bearer token is obtained for the user admin module
    When the Client sends a GET request to "/api/admin/users" on the user admin API
    Then the user admin API response status should be 403
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should equal "You do not have permission to access this resource"

  @TC-DASH-API-06
  Scenario: Verify Admin can deactivate an active Client account when the target user status is ACTIVE
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" is set to ACTIVE with cleanup restore in the user admin module
    When the Admin sends a PATCH deactivate request for "m5user_01" on the user admin API
    Then the user admin API response status should be 200
    And the user admin API JSON boolean "success" should be true
    And the user admin API JSON string "message" should equal "User deactivated successfully."
    And the user admin API JSON string "data.status" should equal "INACTIVE"

  @TC-DASH-API-07
  Scenario: Verify Admin receives a conflict error when attempting to deactivate a Client account that is already INACTIVE
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" is set to INACTIVE with cleanup restore in the user admin module
    When the Admin sends a PATCH deactivate request for "m5user_01" on the user admin API
    Then the user admin API response status should be 409
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should equal "User is already inactive"

  @TC-DASH-API-08
  Scenario: Verify Admin cannot deactivate an Admin account and receives a user not found error when targeting an Admin user ID
    Given an Admin bearer token is obtained for the user admin module
    When the Admin sends a PATCH request to "/api/admin/users/1/deactivate" on the user admin API
    Then the user admin API response status should be 404
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should equal "User not found"
    And the Admin account should remain active in the user admin module

  @TC-DASH-API-09
  Scenario: Verify Client has previously issued credentials invalidated immediately when an Admin deactivates the Client account
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" is logged in with a saved pre-deactivation token in the user admin module
    When the Admin deactivates "m5user_01" and "m5user_01" calls "/api/client/me" with the old token on the user admin API
    Then the user admin API response status should be 401
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should equal "Your account is inactive. Please contact support."

  @TC-DASH-API-10
  Scenario: Verify Admin can reactivate an inactive Client account without restoring pre-deactivation tokens when activating an INACTIVE Client
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" has a pre-deactivation token and is currently INACTIVE in the user admin module
    When the Admin sends a PATCH activate request for "m5user_01" on the user admin API
    Then the user admin API response status should be 200
    And the user admin API JSON boolean "success" should be true
    And the user admin API JSON string "message" should equal "User activated successfully."
    And the user admin API JSON string "data.status" should equal "ACTIVE"
    And the old token for "m5user_01" should still receive 401 while a fresh login succeeds on the user admin API

  @TC-DASH-API-11
  Scenario: Verify Admin receives a conflict error when attempting to activate a Client account that is already ACTIVE
    Given an Admin bearer token is obtained for the user admin module
    And dedicated client "m5user_01" exists as ACTIVE in the user admin module
    When the Admin sends a PATCH activate request for "m5user_01" on the user admin API
    Then the user admin API response status should be 409
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should equal "User is already active"

  @TC-DASH-API-12
  Scenario: Verify Admin can retrieve accurate dashboard summary counts and revenue when categories, plants, sales, and Client users exist
    Given an Admin bearer token is obtained for the user admin module
    When the Admin sends a GET request to "/api/admin/dashboard/summary" on the user admin API
    Then the user admin API response status should be 200
    And the user admin API JSON boolean "success" should be true
    And the user admin API JSON string "message" should equal "Dashboard summary retrieved successfully"
    And the Admin Dashboard summary counts and revenue should match the list endpoints on the user admin API

  @TC-DASH-API-13
  Scenario: Verify Unauthenticated user is rejected from accessing the Admin dashboard summary when no authentication credentials are provided
    When an unauthenticated guest sends a GET request to "/api/admin/dashboard/summary" on the user admin API
    Then the user admin API response status should be 401
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should equal "Authentication required"

  @TC-DASH-API-14
  Scenario: Verify Unauthenticated user can retrieve system health status as UP when checking application availability without authentication
    When an unauthenticated guest sends a GET request to "/api/health" on the health endpoint
    Then the user admin API response status should be 200
    And the user admin API JSON boolean "success" should be true
    And the user admin API JSON string "message" should equal "Application is running"
    And the health endpoint response should report status "UP" and database "UP"

  @TC-DASH-API-15
  Scenario: Verify Admin receives a user not found error when attempting to activate a nonexistent user ID
    Given an Admin bearer token is obtained for the user admin module
    When the Admin sends a PATCH request to "/api/admin/users/99999/activate" on the user admin API
    Then the user admin API response status should be 404
    And the user admin API JSON boolean "success" should be false
    And the user admin API JSON string "message" should equal "User not found"
