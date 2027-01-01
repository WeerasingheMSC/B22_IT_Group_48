@m1 @ui
Feature: Module 1 - Admin Category Management UI

  @TC-CAT-UI-01
  Scenario: Verify Admin can view the default paginated Category List sorted by ID ascending when 12 or more categories exist
    Given at least 12 categories exist in the category module
    And the Admin logs in and opens the Admin Dashboard for the category module
    When the Admin clicks Categories in the navigation menu to open Category List
    Then the Category List page should be active with URL "/admin/categories"
    And the Category List should show at most 10 categories sorted by ID ascending with expected columns and actions

  @TC-CAT-UI-01B @known-bug @BUG-002
  Scenario: Verify Admin top navigation bar displays correct spelling on Category List
    Given the Admin logs in and opens Category List
    Then the Category List top navigation brand should read "QA Training App · Admin"

  @TC-CAT-UI-02
  Scenario: Verify Admin can search categories case-insensitively on the Category List page when entering a mixed-case partial name
    Given main category "Indoor" exists in the category module
    And the Admin logs in and opens Category List
    When the Admin searches for "iNdO" on the Category List page
    Then the Category List should display only categories containing "indo" case-insensitively including "Indoor"

  @TC-CAT-UI-02B @known-bug @BUG-001
  Scenario: Verify Reset button clears the search input box on Category List
    Given sub-category "Leafy" exists under "Indoor" in the category module
    And the Admin logs in and opens Category List
    When the Admin searches for "eAf" and clicks Reset on the Category List page
    Then the Category List should reload all categories and clear the search input box

  @TC-CAT-UI-03
  Scenario: Verify Admin can filter sub-categories on the Category List page when selecting a main category in the Parent filter
    Given main category "Indoor" has at least 2 sub-categories and "Outdoor" also has sub-categories in the category module
    And the Admin logs in and opens Category List
    When the Admin selects parent "Indoor" on the Category List page
    Then the Category List should show only sub-categories with Parent "Indoor"

  @TC-CAT-UI-04
  Scenario: Verify Admin sees an empty-state message on the Category List page when entering a search query matching no categories
    Given the Admin logs in and opens Category List
    When the Admin searches for "zzzzqq" on the Category List page
    Then the Category List should display empty-state message "No category found" with zero rows

  @TC-CAT-UI-05
  Scenario: Verify Admin can sort categories by Parent descending with main categories placed last when clicking the Parent column header
    Given main categories and sub-categories under at least two different parents exist in the category module
    And the Admin logs in and opens Category List
    When the Admin clicks the Parent column header once to sort ascending on the Category List page
    Then the Category List should display main categories first in Parent ascending order
    When the Admin clicks the Parent column header again to sort descending on the Category List page
    Then the Category List should display named parents sorted Z to A first and main categories last on the final page

  @TC-CAT-UI-06
  Scenario: Verify Admin can create a main category when submitting a valid category name without selecting a parent category
    Given the Admin logs in and opens Category List
    When the Admin clicks Add Category to open the Category form
    And the Admin submits a unique valid temporary main category name on the Category form
    Then the Category List should open with success message "Category created successfully" and list the new main category

  @TC-CAT-UI-07
  Scenario: Verify Admin sees a required-field validation error when submitting an empty or whitespace-only Category Name
    Given the Admin logs in and opens the Add Category form
    When the Admin enters name "   " with no parent and clicks Save on the Category form
    Then the Category form should display red name error "Category name is required" and remain on "/admin/categories/add"

  @TC-CAT-UI-08
  Scenario: Verify Admin sees length validation errors when submitting a Category Name with 2 characters or 11 characters
    Given the Admin logs in and opens the Add Category form
    When the Admin enters name "ab" and clicks Save on the Category form
    Then the Category form should display red name error "Category name must be between 3 and 10 characters" and remain on "/admin/categories/add"
    When the Admin enters name "Elevenchars" and clicks Save on the Category form
    Then the Category form should display red name error "Category name must be between 3 and 10 characters" and remain on "/admin/categories/add"

  @TC-CAT-UI-09
  Scenario: Verify Admin sees a duplicate-name validation error when entering an existing category name with different casing under the same parent
    Given a temporary main category is created in the category module
    And the Admin logs in and opens the Add Category form
    When the Admin submits the temporary main category name in uppercase with no parent on the Category form
    Then the Category form should display red name error "Category name already exists" and remain on "/admin/categories/add"

  @TC-CAT-UI-10
  Scenario: Verify Admin can reuse the same sub-category name when selecting different Parent Categories
    Given main categories "Indoor" and "Outdoor" exist in the category module
    And the Admin logs in and opens the Add Category form
    When the Admin creates a unique sub-category name under "Indoor" on the Category form
    Then the Category List should open with success message "Category created successfully"
    When the Admin opens the Add Category form and creates the same sub-category name under "Outdoor"
    Then the Category List should open with success message "Category created successfully"
    And searching that sub-category name on the Category List should show rows under both "Indoor" and "Outdoor"

  @TC-CAT-UI-11
  Scenario: Verify Admin sees only main categories excluding the edited category in the Parent dropdown when editing an existing category
    Given main categories "Indoor" and "Outdoor" and sub-categories exist in the category module
    And the Admin logs in and opens the Edit Category form for "Indoor"
    Then the Parent dropdown on the Category form should contain only main categories and exclude "Indoor" and sub-categories

  @TC-CAT-UI-12
  Scenario: Verify Admin is blocked from moving a main category under another parent when that category has existing sub-categories
    Given main category "Indoor" has at least one sub-category and "Outdoor" exists in the category module
    And the Admin logs in and opens the Edit Category form for "Indoor"
    When the Admin selects parent "Outdoor" and clicks Save on the Category form
    Then the Category form should display parent error "A category with sub-categories cannot be moved under another category"
    And category "Indoor" should remain a main category in the category module

  @TC-CAT-UI-13
  Scenario: Verify Admin is blocked from clearing the parent of a sub-category when that sub-category has attached plants
    Given a dedicated temporary sub-category under "Indoor" with 1 temporary plant exists in the category module
    And the Admin logs in and opens the Edit Category form for the temporary sub-category
    When the Admin clears the Parent selection and clicks Save on the Category form
    Then the Category form should display parent error "A category with plants must stay a sub-category"
    And the temporary sub-category should remain under "Indoor" in the category module

  @TC-CAT-UI-14
  Scenario: Verify Admin sees the singular plant-count error when attempting to delete a sub-category with exactly one plant
    Given a dedicated temporary sub-category under "Indoor" with 1 temporary plant exists in the category module
    And the Admin logs in and opens Category List
    When the Admin searches the temporary sub-category and clicks Delete on the Category List page
    Then the Category List delete dialog should ask to delete the temporary sub-category with Cancel and Delete buttons
    When the Admin confirms deletion on the Category List page
    Then the Category List should display error message "Category cannot be deleted because it has 1 plant." and retain the category

  @TC-CAT-UI-15
  Scenario: Verify Admin can cancel or confirm deletion of an unused category when clicking Delete on the Category List page
    Given an unused temporary main category exists in the category module
    And the Admin logs in and opens Category List
    When the Admin searches the unused temporary category and clicks Delete on the Category List page
    Then the Category List delete dialog should ask to delete the temporary category with Cancel and Delete buttons
    When the Admin cancels deletion on the Category List page
    Then the unused temporary category should remain on the Category List page
    When the Admin clicks Delete again and confirms deletion on the Category List page
    Then the Category List should display success message "Category deleted successfully" and remove the category
