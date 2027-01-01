package com.itqa.group48.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * JUnit 5 suite executing all Module 4 (Inventory and Sales Management) API and UI scenarios.
 * Intentionally ends in "Suite" so default mvn test runs AllModulesRunnerTest once
 * without double-executing Module 4, while -Dtest=M4SalesSuite runs M4 on demand.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m4_inv_sales")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.itqa.group48.hooks,com.itqa.group48.steps")
public class M4SalesSuite {
}
