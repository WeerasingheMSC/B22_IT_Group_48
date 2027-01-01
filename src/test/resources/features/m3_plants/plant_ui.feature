@m3 @ui
Feature: Module 3 - Admin Plant Management UI

  @TC-PLANT-UI-01 @known-bug
  Scenario: Verify Admin can view paginated plants with two-decimal prices and Low stock badges on the Plant List page when stock is below 5
    Given at least 12 plants exist including "Zero Fern" qty 0, "Aloe Vera" qty 4, "Mint Herb" qty 5, and "Snake Plant" price 12.50 in the plant admin module
    And the Admin logs in and opens the Admin Dashboard for the plant admin module
    When the Admin clicks Plants in the navigation menu to open Plant List
    Then the Plant List page should show at most 10 plants sorted by Name ascending with expected columns and two-decimal prices
    And the Plant List should show a yellow Low badge for stock 0 and 4 and no Low badge for stock 5

  @TC-PLANT-UI-02
  Scenario: Verify Admin can search plants case-insensitively on the Plant List page when entering a mixed-case partial name
    Given a temporary plant containing "Lily" exists in the plant admin module
    And the Admin logs in and opens Plant List
    When the Admin searches for "lILy" on the Plant List page
    Then the Plant List should display only plants containing "lily" case-insensitively including the temporary Lily plant

  @TC-PLANT-UI-03
  Scenario: Verify Admin can filter plants on the Plant List page when selecting either a main category or a specific sub-category
    Given main category "Indoor" has sub-category "Cactus" with plants and "Outdoor" also has plants in the plant admin module
    And the Admin logs in and opens Plant List
    When the Admin selects main category filter "All Indoor" on the Plant List page
    Then the Plant List should display only plants under parent category "Indoor"
    When the Admin selects sub-category filter "Cactus" on the Plant List page
    Then the Plant List should display only plants under sub-category "Cactus"

  @TC-PLANT-UI-04
  Scenario: Verify Admin can sort plants on the Plant List page by Quantity and Price ascending or descending when clicking column headers
    Given at least 12 plants with varying prices and quantities exist in the plant admin module
    And the Admin logs in and opens Plant List
    When the Admin clicks the Quantity column header once to sort ascending on the Plant List page
    Then the Plant List rows should be sorted by Quantity ascending
    When the Admin clicks the Quantity column header again to sort descending on the Plant List page
    Then the Plant List rows should be sorted by Quantity descending
    When the Admin clicks the Price column header once to sort ascending on the Plant List page
    Then the Plant List rows should be sorted by Price ascending

  @TC-PLANT-UI-05
  Scenario: Verify Admin sees an empty-state message on the Plant List page when entering a search query matching no plants
    Given the Admin logs in and opens Plant List
    When the Admin searches for "zzzzqq" on the Plant List page
    Then the Plant List should display empty-state message "No plants found" with zero rows

  @TC-PLANT-UI-06
  Scenario: Verify Admin can create a new plant and view it with a two-decimal price on the Plant List page when submitting valid plant details
    Given a valid sub-category exists in the plant admin module
    And the Admin logs in and opens Plant List
    When the Admin clicks Add Plant to open the Plant form
    And the Admin submits a unique valid plant with price "12.5" and quantity "10" on the Plant form
    Then the Plant List should open with success message "Plant created successfully" and show the new plant at price "12.50" and quantity 10

  @TC-PLANT-UI-07
  Scenario: Verify Admin sees all four required-field validation errors when submitting the Add Plant form with all fields empty
    Given the Admin logs in and opens the Add Plant form
    When the Admin leaves all fields empty and clicks Save on the Plant form
    Then the Plant form should show red required errors for Name, Category, Price, and Quantity and stay on "/admin/plants/add"

  @TC-PLANT-UI-08
  Scenario: Verify Admin sees a price limit error at 10000.01 and succeeds at 10000.00 when testing the upper price boundary on the Add Plant form
    Given a valid sub-category exists in the plant admin module
    And the Admin logs in and opens the Add Plant form
    When the Admin fills a unique valid plant with quantity "1" and price "10000.01" and clicks Save expecting error on the Plant form
    Then the Plant form should display red price error "Price cannot exceed 10000.00"
    When the Admin changes price to "10000.00" and clicks Save expecting redirect on the Plant form
    Then the Plant List should open with success message "Plant created successfully" and show the new plant at price "10,000.00"

  @TC-PLANT-UI-09 @known-bug @BUG-005
  Scenario: Verify Admin sees price validation errors on the Add Plant form when entering a Price with 3 decimal places or a value of 0
    Given a valid sub-category exists in the plant admin module
    And the Admin logs in and opens the Add Plant form
    When the Admin fills a unique valid plant with quantity "5" and price "10.505" and clicks Save expecting error on the Plant form
    Then the Plant form should display red price error "Price can have at most 2 decimal places"
    When the Admin changes price to "0" and clicks Save expecting error on the Plant form
    Then the Plant form should display red price error "Price must be greater than 0" and stay on "/admin/plants/add"

  @TC-PLANT-UI-10
  Scenario: Verify Admin sees a negative-quantity validation error on the Add Plant form when entering a Quantity of -1
    Given a valid sub-category exists in the plant admin module
    And the Admin logs in and opens the Add Plant form
    When the Admin fills a unique valid plant with price "5.00" and quantity "-1" and clicks Save expecting error on the Plant form
    Then the Plant form should display red quantity error "Quantity cannot be negative" and stay on "/admin/plants/add"

  @TC-PLANT-UI-11
  Scenario: Verify Admin sees a duplicate-name validation error on the Add Plant form when entering an existing plant name in uppercase
    Given a temporary plant exists with price 12.5 and quantity 10 in the plant admin module
    And the Admin logs in and opens the Add Plant form
    When the Admin submits the temporary plant name in uppercase with price "9" and quantity "3" on the Plant form
    Then the Plant form should display red name error "Plant name already exists" and stay on "/admin/plants/add"

  @TC-PLANT-UI-12
  Scenario: Verify Admin sees only sub-categories in the Category dropdown on the Add Plant page when main and sub-categories exist
    Given main category "Indoor" has sub-categories in the plant admin module
    And the Admin logs in and opens the Add Plant form
    Then the Category dropdown on the Plant form should list sub-categories and exclude main categories like "Indoor"

  @TC-PLANT-UI-13
  Scenario: Verify Admin sees a plant not found error for an unknown ID and returns to the Plant List when clicking Cancel on a valid Edit Plant page
    Given a temporary plant exists with price 12.5 and quantity 10 in the plant admin module
    And the Admin logs in and opens the Edit Plant form for ID 99999
    Then the Plant form should display "Plant not found" with a Back to Plants button
    When the Admin opens Plant List, edits the temporary plant name without saving, and clicks Cancel on the Plant form
    Then the browser should return to Plant List and the temporary plant name should remain unchanged

  @TC-PLANT-UI-14
  Scenario: Verify Admin can cancel or confirm deletion of a plant without sales records when clicking Delete on the Plant List page
    Given a temporary plant with zero sales exists in the plant admin module
    And the Admin logs in and opens Plant List
    When the Admin searches the temporary plant and clicks Delete on the Plant List page
    Then the Plant List delete dialog should ask to delete the temporary plant with Cancel and Delete buttons
    When the Admin cancels deletion on the Plant List page
    Then the temporary plant should remain on the Plant List page
    When the Admin clicks Delete again and confirms deletion on the Plant List page
    Then the Plant List should display success message "Plant deleted successfully" and remove the plant

  @TC-PLANT-UI-15
  Scenario: Verify Admin is blocked from deleting a plant on the Plant List page when that plant has existing sales records
    Given a temporary plant with a temporary sales record exists in the plant admin module
    And the Admin logs in and opens Plant List
    When the Admin searches the sold temporary plant, clicks Delete, and confirms deletion on the Plant List page
    Then the Plant List should display error message "Plant cannot be deleted because it has sales records." and retain the plant
