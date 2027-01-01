@m4 @ui
Feature: Module 4 - Inventory and Sales Management UI

  @TC-SALES-UI-01
  Scenario: Verify Admin can view the Sales list with required columns, descending date order, and Customer labels when Admin sales and Client purchases exist
    Given plant "Rose Red" is ensured in the sales module UI with price 1250.00 and stock 3 and registered for restore
    And plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And an Admin sale of 2 units of "Rose Red" and a Client purchase of 1 unit of "Snake Plant" exist in the sales module
    When the Admin logs into the Sales List page
    Then the Sales List page should show summary line, columns, descending dates, thousands-separated totals, Customer badges, and Sell Plant button

  @TC-SALES-UI-02
  Scenario: Verify Admin can search sales case-insensitively by plant name and customer on the Sales List page when entering partial search terms
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And an Admin sale of 1 units of "Snake Plant" and a Client purchase of 1 unit of "Snake Plant" exist in the sales module
    And the Admin logs into the Sales List page
    When the Admin searches "snake" on the Sales List page
    Then all displayed rows on the Sales List page should match "snake" case-insensitively
    When the Admin resets filters and searches "ADMIN" on the Sales List page
    Then all displayed rows on the Sales List page should match "ADMIN" case-insensitively
    When the Admin resets filters and searches "use" on the Sales List page
    Then all displayed rows on the Sales List page should match "use" case-insensitively

  @TC-SALES-UI-03
  Scenario: Verify Admin can filter sales on the Sales List page when selecting All, Admin, or Client in the Customer Type filter
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And an Admin sale of 1 units of "Snake Plant" and a Client purchase of 1 unit of "Snake Plant" exist in the sales module
    And the Admin logs into the Sales List page
    Then the default Customer Type filter on the Sales List page should be "ALL" showing both Admin and Client rows
    When the Admin selects Customer Type "ADMIN" on the Sales List page
    Then all displayed rows on the Sales List page should have Customer "Admin"
    When the Admin selects Customer Type "CLIENT" on the Sales List page
    Then all displayed rows on the Sales List page should be Client usernames without "Admin"
    When the Admin selects Customer Type "ALL" on the Sales List page
    Then all displayed rows on the Sales List page should include both Admin and Client sales again

  @TC-SALES-UI-04
  Scenario: Verify Admin can filter sales by an inclusive single Sri Lanka calendar day on the Sales List page when Sold from equals Sold to
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And a fresh Admin sale of "Snake Plant" is seeded today in Sri Lanka time for the sales module
    And the Admin logs into the Sales List page
    When the Admin filters the Sales List page by today's Sri Lanka date for both Sold from and Sold to
    Then the Sales List page should display only sales from today's Sri Lanka calendar day

  @TC-SALES-UI-05
  Scenario: Verify Admin sees a date range validation error below Sold to and current results are kept when Sold from is after Sold to
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And an Admin sale of 1 units of "Snake Plant" is seeded for the Sales List page
    And the Admin logs into the Sales List page
    When the Admin enters inverted dates Sold from "2026-11-30" and Sold to "2026-11-01" on the Sales List page
    Then the Sales List page should show date validation error "\"Sold to\" must be on or after \"Sold from\"" and keep existing rows

  @TC-SALES-UI-06
  Scenario: Verify Admin can sort sales by Total price and sees an empty-state message on the Sales List page when no sales match a search
    Given plant "Rose Red" is ensured in the sales module UI with price 1250.00 and stock 3 and registered for restore
    And plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And an Admin sale of 2 units of "Rose Red" and a Client purchase of 1 unit of "Snake Plant" exist in the sales module
    And the Admin logs into the Sales List page
    Then sorting by Total price on the Sales List page should reorder rows ascending then descending
    When the Admin searches "zzzzqq" on the Sales List page
    Then the Sales List page should display empty state "No sales found" with zero rows

  @TC-SALES-UI-07
  Scenario: Verify Admin sees only in-stock plants sorted alphabetically with stock labels in the Sell Plant dropdown when in-stock and zero-stock plants exist
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10
    And plant "Zero Fern" is ensured in the sales module UI with price 12.50 and stock 0
    And the Admin logs into the Sales List page
    When the Admin clicks Sell Plant on the Sales List page
    Then the Sell Plant page dropdown should list only in-stock plants alphabetically including "Snake Plant (Stock: 10)" and excluding "Zero Fern"

  @TC-SALES-UI-08
  Scenario: Verify Admin can record a plant sale on the Sell Plant page and observe reduced stock when submitting a valid plant and quantity
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And the Admin opens the Sell Plant page
    When the Admin selects "Snake Plant" and enters quantity "3" on the Sell Plant page
    Then the Sell Plant page price summary should display unit price "12.50", quantity 3, and total "37.50"
    When the Admin submits the sale on the Sell Plant page
    Then the Sales List page should show success alert "Sale completed successfully" and a top row for "Snake Plant", quantity 3, total "37.50", and Admin badge
    And the Admin Plants page in the sales module should display stock 7 for "Snake Plant"

  @TC-SALES-UI-09
  Scenario: Verify Admin sees an over-stock error on the Sell Plant page and stock remains unchanged when entering a quantity exceeding available stock
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 7 and registered for restore
    And the Admin opens the Sell Plant page
    When the Admin selects "Snake Plant", enters quantity "8", and clicks Sell on the Sell Plant page
    Then the Sell Plant page should display quantity error "Only 7 items available in stock" and keep stock for "Snake Plant" at 7

  @TC-SALES-UI-09B @known-bug @BUG-008
  Scenario: Verify Admin Sell Plant form hides price summary on invalid over-stock quantity and clears stock error when corrected to valid quantity
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And the Admin opens the Sell Plant page
    When the Admin selects "Snake Plant", enters quantity "11", and clicks Sell on the Sell Plant page
    And the Admin changes quantity to "3" on the Sell Plant page
    Then the Sell Plant page should clear the invalid stock error on the quantity field

  @TC-SALES-UI-10
  Scenario: Verify Admin sees required-field and minimum quantity validation errors on the Sell Plant page when submitting empty fields or quantity 0
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10
    And the Admin opens the Sell Plant page
    When the Admin submits empty Plant and Quantity on the Sell Plant page
    Then the Sell Plant page should show red validation errors "Plant is required" and "Quantity is required"
    When the Admin selects "Snake Plant", enters quantity "0", and clicks Sell on the Sell Plant page
    Then the Sell Plant page should show red quantity validation error "Quantity must be greater than 0" and keep stock for "Snake Plant" at 10

  @TC-SALES-UI-11
  Scenario: Verify Admin sees a whole-number validation error on the Sell Plant page when submitting a decimal quantity
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10
    And the Admin opens the Sell Plant page
    When the Admin selects "Snake Plant", enters quantity "1.5", and clicks Sell on the Sell Plant page
    Then the Sell Plant page should show red quantity validation error "Quantity must be a whole number" and keep stock for "Snake Plant" at 10

  @TC-SALES-UI-12
  Scenario: Verify Admin sees an out-of-stock error on the Sell Plant page when the selected plant sells out before form submission
    Given plant "Palm Single" is ensured in the sales module UI with price 10.00 and stock 1 and registered for restore
    And the Admin opens the Sell Plant page
    When the Admin selects "Palm Single" on the Sell Plant page
    And another session sells 1 unit of "Palm Single" via API while the Admin is on the Sell Plant page
    And the Admin enters quantity "1" and clicks Sell on the Sell Plant page
    Then the Sell Plant page should show out-of-stock alert "This plant is out of stock", remove "Palm Single" from the dropdown, and keep stock at 0

  @TC-SALES-UI-13
  Scenario: Verify Admin returns to the Sales List page without creating a sale when clicking Cancel on the Sell Plant page
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10
    And the Admin opens the Sell Plant page
    When the Admin selects "Snake Plant" and enters quantity "1" on the Sell Plant page
    And the Admin clicks Cancel on the Sell Plant page
    Then the browser should be on the Sales List page with no sale created and stock for "Snake Plant" at 10

  @TC-SALES-UI-14
  Scenario: Verify Admin can cancel and then confirm sale deletion on the Sales List page with stock restored when deleting a sale
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And an Admin sale of 3 units of "Snake Plant" is seeded for the Sales List page
    And the Admin logs into the Sales List page
    When the Admin clicks Delete on the 3-unit "Snake Plant" row for "Admin" on the Sales List page
    Then the Sales List page should show delete confirmation for 3 units of "Snake Plant" to "Admin" with Cancel and Delete buttons
    When the Admin cancels the delete confirmation dialog on the Sales List page
    Then the 3-unit "Snake Plant" row for "Admin" should still exist on the Sales List page with stock at 7
    When the Admin clicks Delete on the 3-unit "Snake Plant" row for "Admin" on the Sales List page
    And the Admin confirms the delete confirmation dialog on the Sales List page
    Then the Sales List page should show success alert "Sale deleted successfully" and remove the deleted sale
    And the Admin Plants page in the sales module should display stock 10 for "Snake Plant"

  @TC-SALES-UI-15
  Scenario: Verify Admin can delete a Client purchase on the Sales List page and remove it from the Client purchases view with stock restored when confirming deletion
    Given plant "Snake Plant" is ensured in the sales module UI with price 12.50 and stock 10 and registered for restore
    And the Client purchases 1 unit of "Snake Plant" via API for the Sales List page sync test
    And the Client session checks "Snake Plant" quantity 1 on My Purchases before deletion on the Sales List page
    And the Admin logs into the Sales List page
    When the Admin clicks Delete on the 1-unit "Snake Plant" row for "user" on the Sales List page
    And the Admin confirms the delete confirmation dialog on the Sales List page
    Then the Sales List page should show success alert "Sale deleted successfully" and remove the deleted sale
    And reloading Client My Purchases in the sales module should remove the deleted "Snake Plant" quantity 1 purchase and stock should increase by 1
