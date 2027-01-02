@m6 @ui
Feature: Module 6 - Client Purchasing and My Purchases UI

  @TC-PURCH-UI-01
  Scenario: Verify Client sees plant unit price, exact stock, default quantity 1, and action buttons on the Buy Plant page when opening an in-stock plant
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10
    And the default client logs into the UI
    When the client navigates from the catalog to buy "Snake Plant"
    Then the Buy Plant page should display plant "Snake Plant", unit price "12.50", and available stock "10"
    And the quantity input should default to "1", total price should display "12.50", and Confirm Purchase and Cancel should be visible

  @TC-PURCH-UI-02
  Scenario: Verify Client sees Total Price recalculate automatically on the Buy Plant page when changing the quantity input
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Snake Plant"
    When the client enters quantity "3"
    Then the displayed Total Price should be "37.50"
    When the client enters quantity "5"
    Then the displayed Total Price should be "62.50"

  @TC-PURCH-UI-02B @known-bug @BUG-012
  Scenario: Verify Client sees accurate Total Price of 125.00 on the Buy Plant page when entering boundary quantity 10
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Snake Plant"
    When the client enters quantity "10"
    Then the displayed Total Price should be "125.00"

  @TC-PURCH-UI-03 @known-bug @BUG-011
  Scenario: Verify Client can complete a purchase on the Buy Plant page with reduced stock and Admin sales updated when submitting a valid quantity
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10 and registered for restore
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Snake Plant"
    When the client enters quantity "2" and submits the purchase
    Then the browser should redirect to My Purchases with success message "Purchase completed successfully."
    And the My Purchases table should list "Snake Plant" with quantity 2, unit price "12.50", and total price "25.00"
    And the Admin sales page should display a sale for "Snake Plant" with quantity 2 and customer "user"
    And reopening the Buy Plant page for "Snake Plant" should show available stock "8"

  @TC-PURCH-UI-04
  Scenario: Verify Client sees an out-of-stock message and a disabled Confirm Purchase button on the Buy Plant page when opening a zero-stock plant
    Given plant "Zero Fern" is ensured with price 12.50 and stock 0
    And the default client logs into the UI
    When the client opens the Buy Plant page directly for "Zero Fern"
    Then the Buy Plant page should show out-of-stock banner "This plant is out of stock"
    And the Confirm Purchase button should be disabled

  @TC-PURCH-UI-05
  Scenario: Verify Client sees a plant not found error on the Buy Plant page when navigating to a nonexistent plant ID
    Given the default client logs into the UI
    When the client opens the Buy Plant page directly for ID "99999"
    Then the Buy Plant page should display "Plant not found" with a Back to Catalog link and hide Confirm Purchase
    When the client clicks Back to Catalog
    Then the browser URL should end with "/client/plants"

  @TC-PURCH-UI-06
  Scenario: Verify Client sees a required-field validation error in red on the Buy Plant page when clearing Quantity and submitting
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Snake Plant"
    When the client enters quantity "" and clicks Confirm Purchase
    Then the displayed Total Price should show a dash placeholder
    And a red quantity validation error "Quantity is required" should be displayed on the Buy Plant page

  @TC-PURCH-UI-07 @known-bug
  Scenario: Verify Client sees quantity validation errors on the Buy Plant page when submitting 0 or a decimal quantity
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Snake Plant"
    When the client enters quantity "0" and clicks Confirm Purchase
    Then the displayed Total Price should show a dash placeholder
    And a red quantity validation error "Quantity must be greater than 0" should be displayed on the Buy Plant page
    When the client enters quantity "1.5" and clicks Confirm Purchase
    Then the displayed Total Price should show a dash placeholder
    And a red quantity validation error "Quantity must be a whole number" should be displayed on the Buy Plant page

  @TC-PURCH-UI-08
  Scenario: Verify Client sees an over-stock error on the Buy Plant page with stock unchanged when entering a quantity exceeding available stock
    Given plant "Snake Plant" is ensured with price 12.50 and stock 8 and registered for restore
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Snake Plant"
    When the client enters quantity "9" and clicks Confirm Purchase
    Then the Buy Plant page should show error "Only 8 items available in stock"
    And the stock for "Snake Plant" should remain 8

  @TC-PURCH-UI-09
  Scenario: Verify Client purchase is rejected on the Buy Plant page when available stock drops below the requested quantity before submission
    Given plant "Rose Red" is ensured with price 1250.00 and stock 3 and registered for restore
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Rose Red"
    When the client enters quantity "3"
    And an Admin sells 2 units of "Rose Red" via API in the background
    And the client clicks Confirm Purchase
    Then the Buy Plant page should show error "Only 1 items available in stock"
    And the Buy Plant page should refresh Available Stock to "1"
    And the stock for "Rose Red" should remain 1

  @TC-PURCH-UI-10
  Scenario: Verify Client returns to the Plant Details page without creating a purchase when clicking Cancel on the Buy Plant page
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10
    And the default client logs into the UI
    And the client opens the Buy Plant page for "Snake Plant"
    When the client enters quantity "2" and clicks Cancel
    Then the browser should navigate to the Plant Details page for "Snake Plant"
    And the stock for "Snake Plant" should remain 10

  @TC-PURCH-UI-11
  Scenario: Verify Guest is redirected to the Client login page and returned to My Purchases after signing in when opening My Purchases unauthenticated
    When an unauthenticated guest opens "/client/purchases"
    Then the browser should redirect to the Client login page with returnTo "/client/purchases"
    When the guest logs in as the default client on the login page
    Then the browser URL should end with "/client/purchases"

  @TC-PURCH-UI-12 @known-bug
  Scenario: Verify Client sees only their own purchases sorted newest first with read-only rows on My Purchases when multiple Clients have purchases
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10 and registered for restore
    And plant "Peer Orchid" is ensured with price 75.00 and stock 5
    And a peer Client "peer_m6" with email "peer_m6@example.com" exists for UI isolation check
    And the default client purchases 1 unit of "Snake Plant" and peer "peer_m6" purchases 1 unit of "Peer Orchid"
    And the default client logs into the UI
    When the client opens My Purchases
    Then the My Purchases navigation bar should display "QA Training App", "Plants", "user", "My Purchases", and "Logout"
    And the My Purchases summary line and read-only columns should be displayed with Sri Lanka timestamps
    And the My Purchases table should not contain peer plant "Peer Orchid"

  @TC-PURCH-UI-13
  Scenario: Verify Client can sort purchases by Plant name, Total price, and Quantity on My Purchases when multiple purchases exist
    Given the default client has at least 3 varied purchases across different plants, quantities, and totals
    And the default client logs into the UI
    When the client opens My Purchases
    Then sorting by "plantName" should order rows alphabetically ascending and descending
    And sorting by "totalPrice" should order rows numerically ascending and descending
    And sorting by "quantity" should order rows numerically ascending and descending
    And the Unit Price column header should not be sortable

  @TC-PURCH-UI-14 @known-bug
  Scenario: Verify Client sees an empty-state message on My Purchases when the logged-in Client has made no purchases
    Given a brand-new client with zero purchases registers and logs into the UI
    When the client opens My Purchases
    Then the My Purchases page should display the empty-state message and Browse plants button with zero table rows

  @TC-PURCH-UI-15
  Scenario: Verify Client sees original unit price and total price preserved on My Purchases when an Admin updates the plant price afterward
    Given plant "Snake Plant" is ensured with price 12.50 and stock 10 and registered for restore
    And the default client purchases 2 units of "Snake Plant" at the current price
    And an Admin updates "Snake Plant" price to 20.00
    And the default client logs into the UI
    When the client opens My Purchases
    Then the latest 2-unit "Snake Plant" purchase row should still display unit price "12.50" and total price "25.00"
    When the default client purchases 1 more unit of "Snake Plant" at the updated price and reloads My Purchases
    Then the newest row should display unit price "20.00" and total price "20.00" while the earlier row remains "12.50" and "25.00"
