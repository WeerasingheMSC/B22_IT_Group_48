@m2 @ui
Feature: Module 2 - Client Registration, Plant Catalog, and Plant Details UI

  @TC-REG-UI-01
  Scenario: Verify Guest can register a new Client account and return to login when submitting valid registration details on the registration form
    Given a guest opens the client registration page
    When the guest submits valid unique registration details on the registration page
    Then the registration page should redirect to login with banner "Registration successful. Please log in." and guest header

  @TC-REG-UI-02
  Scenario: Verify Guest sees required-field errors for all five inputs and masked passwords when submitting an empty registration form
    Given a guest opens the client registration page
    When the guest verifies password masking and submits an empty registration page
    Then all five registration page inputs should show required errors and login link

  @TC-REG-UI-03
  Scenario: Verify Guest cannot register a new account when entering a Full Name with only one character after trimming spaces
    Given a guest opens the client registration page
    When the guest submits registration details with Full Name " N ", Email "nimal.bound@example.com", Username "nimal_bnd", Password "Secret@123", and Confirm Password "Secret@123" on the registration page
    Then the registration page field "fullName" should show red error "Full name must be between 2 and 50 characters" and remain on registration

  @TC-REG-UI-04
  Scenario: Verify Guest sees an email format validation error when entering an email without a valid top-level domain on the registration form
    Given a guest opens the client registration page
    When the guest submits registration details with Full Name "Kamal Perera", Email "kamal@example", Username "kamal_01", Password "Secret@123", and Confirm Password "Secret@123" on the registration page
    Then the registration page field "email" should show red error "Please enter a valid email address" and remain on registration

  @TC-REG-UI-05
  Scenario: Verify Guest sees a username length validation error when entering a Username shorter than 4 characters
    Given a guest opens the client registration page
    When the guest submits registration details with Full Name "Kamal Perera", Email "kamal.short@example.com", Username "abc", Password "Secret@123", and Confirm Password "Secret@123" on the registration page
    Then the registration page field "username" should show red error "Username must be between 4 and 20 characters" and remain on registration

  @TC-REG-UI-06
  Scenario: Verify Guest sees a username character validation error when entering a Username with disallowed special characters
    Given a guest opens the client registration page
    When the guest submits registration details with Full Name "Kamal Perera", Email "kamal.char@example.com", Username "abc#12", Password "Secret@123", and Confirm Password "Secret@123" on the registration page
    Then the registration page field "username" should show red error "Username can only contain letters, numbers and underscores" and remain on registration

  @TC-REG-UI-07
  Scenario: Verify Guest sees a password complexity validation error when entering a Password without an uppercase letter
    Given a guest opens the client registration page
    When the guest submits registration details with Full Name "Kamal Perera", Email "kamal.pw@example.com", Username "kamal_pw01", Password "password1", and Confirm Password "password1" on the registration page
    Then the registration page field "password" should show red error "Password must contain at least one uppercase letter, one lowercase letter and one number" and remain on registration

  @TC-REG-UI-08
  Scenario: Verify Guest sees a password mismatch validation error when Confirm Password differs from Password
    Given a guest opens the client registration page
    When the guest submits registration details with Full Name "Kamal Perera", Email "kamal.match@example.com", Username "kamal_match", Password "Secret@123", and Confirm Password "Secret@124" on the registration page
    Then the registration page field "confirmPassword" should show red error "Passwords do not match" and remain on registration

  @TC-REG-UI-09
  Scenario: Verify Guest sees case-insensitive uniqueness errors on the registration form when submitting an existing username or email with different letter casing
    Given the M2 catalog module ensures an existing UI client with email "m2.dup.ui@example.com"
    And a guest opens the client registration page
    When the guest submits duplicate username "uSeR" with a unique email on the registration page
    Then the registration page field "username" should show red error "Username is already taken" and remain on registration
    When the guest submits a unique username with uppercase existing email on the registration page
    Then the registration page field "email" should show red error "Email is already registered" and remain on registration

  @TC-REG-UI-10
  Scenario: Verify Client is redirected to the plant catalog when navigating directly to the registration page while logged in
    Given the default client logs in for the M2 catalog module UI
    When the logged-in client navigates directly to the registration page
    Then the logged-in client should be redirected to the Plant Catalog without showing the registration form

  @TC-CTLG-UI-11
  Scenario: Verify Guest is redirected to the plant catalog displaying 12 plants per page with two-decimal prices when visiting the Client root path
    Given the M2 catalog module seeds at least 13 plants for UI testing
    When a guest navigates to the Client root path on the Plant Catalog module
    Then the Plant Catalog should display guest navigation, 12 sorted cards with two-decimal prices, and summary line
    When the guest navigates to page 2 of the Plant Catalog
    Then page 2 of the Plant Catalog should display the remaining plants

  @TC-CTLG-UI-12
  Scenario: Verify Guest can search plants case-insensitively and sees an empty-state message when searching matching and non-matching terms in the catalog
    Given the M2 catalog module seeds at least 13 plants for UI testing
    And a guest opens the Plant Catalog page
    When the guest searches "sNaKe" on the Plant Catalog page
    Then the Plant Catalog should display matching plants containing "snake" including "Snake Plant"
    When the guest resets filters and searches "zzzzqq" on the Plant Catalog page
    Then the Plant Catalog should display "No plants found" with zero cards and no summary line

  @TC-CTLG-UI-13 @known-bug @BUG-004
  Scenario: Verify Client can filter sub-category plants by main category and observe accurate stock badges when viewing plants with 0, 1 to 4, and 5 or more stock
    Given the M2 catalog module seeds at least 13 plants for UI testing
    And the default client logs in for the M2 catalog module UI
    And the client opens the Plant Catalog page for M2 filtering
    When the client selects main category "Indoor" on the Plant Catalog page
    Then only "Indoor" plants should be shown on the Plant Catalog page
    When the client selects sort option "price-desc" on the Plant Catalog page
    Then the Plant Catalog cards should be ordered by price descending
    And the Plant Catalog should show accurate stock badges for "Zero Fern", "Badge One", "Aloe Vera", and "Snake Plant"

  @TC-PDET-UI-14
  Scenario: Verify Guest can view Plant Details with category path, return to catalog, and is redirected to login when clicking Buy on an in-stock plant
    Given the M2 catalog module seeds at least 13 plants for UI testing
    And a guest opens the Plant Catalog page
    When the guest searches "sNaKe" on the Plant Catalog page
    And the guest clicks plant "Snake Plant" on the Plant Catalog page
    Then the Plant Details page should display "Snake Plant" under "Indoor > ", price "12.50", and availability
    When the guest clicks Back to Catalog on the Plant Details page
    Then the Plant Catalog should preserve search term "sNaKe" after returning from details
    When the guest reopens "Snake Plant" on the Plant Catalog and clicks Buy on the Plant Details page
    Then the guest should be redirected to login with returnTo for Plant Details buy page

  @TC-PDET-UI-15
  Scenario: Verify Guest sees a plant not found error on the Plant Details page when navigating to a nonexistent plant ID
    When a guest navigates directly to Plant Details ID "88888"
    Then the Plant Details page should display not found message "Plant not found" and "The plant may have been removed or the link is incorrect."
