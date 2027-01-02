@m5 @ui
Feature: Module 5 - User Administration and Dashboard UI

  @TC-DASH-UI-01
  Scenario: Verify Admin can view only Client accounts with accurate status badges and actions on the User Management page when Active and Inactive Clients exist
    Given dedicated client "m5user_01" is set to INACTIVE with cleanup restore in the user admin module
    And the Admin logs in and opens User Management
    Then the User Management page should list only Client accounts sorted newest first with valid badges and actions

  @TC-DASH-UI-02
  Scenario: Verify Admin can search users case-insensitively by username or email on the User Management page when entering partial search text
    Given dedicated client "m5user_01" exists as ACTIVE in the user admin module
    And the Admin logs in and opens User Management
    When the Admin searches for "M5USER" on the User Management page
    Then the User Management table should display users matching "m5user" including "m5user_01"
    When the Admin searches for "@EXAMPLE" on the User Management page
    Then the User Management table should display users matching "@example" including "m5user_01"

  @TC-DASH-UI-03
  Scenario: Verify Admin can filter users by status and sees an empty-state message on the User Management page when applying status filters or an unmatched search
    Given dedicated client "m5user_01" is set to INACTIVE with cleanup restore in the user admin module
    And the Admin logs in and opens User Management
    Then the User Management default status filter should be "ALL"
    When the Admin selects status filter "INACTIVE" on the User Management page
    Then all displayed rows on the User Management page should have status "Inactive"
    When the Admin selects status filter "ACTIVE" on the User Management page
    Then all displayed rows on the User Management page should have status "Active"
    When the Admin selects status filter "ALL" and searches "zzzzqq" on the User Management page
    Then the User Management page should display empty-state message "No users found" with zero rows

  @TC-DASH-UI-04
  Scenario: Verify Admin can sort users by Username and Registered Date on the User Management page when clicking column headers
    Given at least 3 Client accounts exist in the user admin module
    And the Admin logs in and opens User Management
    When the Admin clicks the Username column header once to sort ascending on the User Management page
    Then the User Management rows should be sorted alphabetically by Username ascending
    When the Admin clicks the Username column header again to sort descending on the User Management page
    Then the User Management rows should be sorted alphabetically by Username descending
    When the Admin clicks the Registered Date column header on the User Management page
    Then the User Management rows should reorder by Registered Date

  @TC-DASH-UI-05 @known-bug @BUG-009
  Scenario: Verify Admin sees a confirmation prompt and can cancel or confirm deactivation on the User Management page when deactivating an Active Client
    Given dedicated client "m5user_01" is set to ACTIVE with cleanup restore in the user admin module
    And the Admin logs in and opens User Management
    When the Admin searches "m5user_01" and clicks Deactivate on the User Management page
    Then the User Management deactivation dialog should display title "Deactivate user" and message for "m5user_01" with Cancel and Deactivate buttons
    When the Admin clicks Cancel in the User Management deactivation dialog
    Then "m5user_01" should remain Active on the User Management page

  @TC-DASH-UI-06
  Scenario: Verify Admin can activate an Inactive Client immediately without a confirmation prompt when clicking Activate on the User Management page
    Given dedicated client "m5user_01" is set to INACTIVE with cleanup restore in the user admin module
    And the Admin logs in and opens User Management
    When the Admin searches "m5user_01" and clicks Activate on the User Management page
    Then the User Management page should activate "m5user_01" immediately with message "User activated successfully." and no modal

  @TC-DASH-UI-07
  Scenario: Verify Admin sees a newly registered Client in the User Management list and incremented Dashboard counts when a Guest completes registration
    Given the Admin logs in and records initial counts on the Admin Dashboard
    When a Guest registers a new unique Client account on the registration page for the user admin module
    Then the newly registered Client should appear first in User Management as Active and increment Admin Dashboard client counts by 1

  @TC-DASH-UI-08
  Scenario: Verify Client has their active session ended and login rejected on the login page when the account is deactivated by an Admin
    Given dedicated client "m5user_01" is set to ACTIVE with cleanup restore in the user admin module
    And a separate Client browser session is logged in as "m5user_01" for the user admin module
    When the Admin deactivates "m5user_01" on the User Management page
    Then the Client session opening My Purchases should be redirected to login with "Your account is inactive. Please contact support." in the user admin module
    And attempting Client login as "m5user_01" with wrong password then valid password should show exact SRS errors in the user admin module

  @TC-DASH-UI-09
  Scenario: Verify Guest can still browse the plant catalog with historical sales records retained by Admin when a Client account is deactivated
    Given dedicated client "m5user_01" has a historical purchase and is deactivated with cleanup restore in the user admin module
    When an unauthenticated Guest opens the plant catalog in the user admin module
    Then the Guest catalog should load normally without requiring login for the user admin module
    And the Admin Sales page should retain the historical purchase for "m5user_01" in the user admin module

  @TC-DASH-UI-10
  Scenario: Verify Admin user search treats percent and underscore characters literally on the User Management page when searching usernames with wildcard characters
    Given dedicated clients "m5user_01" and "m5userX01" exist in the user admin module
    And the Admin logs in and opens User Management
    When the Admin searches for "m5user_0" on the User Management page
    Then the User Management table should display "m5user_01" and exclude "m5userX01"
    When the Admin searches for "%" on the User Management page
    Then the User Management page should display empty-state message "No users found" with zero rows

  @TC-DASH-UI-11
  Scenario: Verify Admin lands on the Dashboard with an active menu highlight and accurate summary counts when logging in with store data present
    When the Admin logs in at "/admin/login" for the Admin Dashboard
    Then the Admin Dashboard should be active with four summary cards matching API totals and formatted numbers

  @TC-DASH-UI-11B @known-bug @BUG-010
  Scenario: Verify clicking View users link on the Admin Dashboard navigates to the User Management page
    Given the Admin logs in and opens the Admin Dashboard
    When the Admin clicks the View users link on the Admin Dashboard
    Then the browser should navigate to "/admin/users" from the Admin Dashboard

  @TC-DASH-UI-12
  Scenario: Verify Admin sees Dashboard user status and low-stock counts update accurately when a Client is deactivated and a plant stock drops to 0
    Given dedicated client "m5user_01" is set to ACTIVE with cleanup restore in the user admin module
    And a temporary plant with quantity 6 exists for the Admin Dashboard low-stock update check
    And the Admin logs in and records initial counts on the Admin Dashboard
    When the Admin deactivates "m5user_01" on User Management and updates the temporary plant quantity to 0 in the user admin module
    Then returning to the Admin Dashboard should show Active decreased by 1, Inactive increased by 1, and Low stock increased by 1

  @TC-DASH-UI-13
  Scenario: Verify Unauthenticated user is redirected to the Admin login page when directly accessing Admin dashboard or user management pages
    When an unauthenticated Guest navigates directly to "/admin/dashboard" in the user admin module
    Then the browser should redirect to "/admin/login" without exposing Admin Dashboard data
    When an unauthenticated Guest navigates directly to "/admin/users" in the user admin module
    Then the browser should redirect to "/admin/login" without exposing User Management data

  @TC-DASH-UI-14
  Scenario: Verify Guest cannot register with a deactivated Client username when attempting new registration on the Client registration page
    Given dedicated client "m5user_01" is set to INACTIVE with cleanup restore in the user admin module
    When a Guest attempts to register with inactive username "m5user_01" on the registration page for the user admin module
    Then the registration form should display red error "Username is already taken" for the user admin module

  @TC-DASH-UI-15
  Scenario: Verify Admin Dashboard total sales count and two-decimal revenue include Client purchases when a Client completes a new purchase
    Given plant "Snake Plant" is ensured at price 12.50 with stock at least 2 in the user admin module
    And the Admin logs in and records initial sales and revenue on the Admin Dashboard
    When a Client completes a purchase of 1 "Snake Plant" at 12.50 for the Admin Dashboard sales check
    Then reloading the Admin Dashboard should show total sales increased by 1 and revenue increased by 12.50 with two decimals
