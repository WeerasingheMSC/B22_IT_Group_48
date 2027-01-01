package com.itqa.group48.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * JUnit 5 suite executing all Module 2 (Registration, Category Lookup & Client Catalog) API and UI scenarios.
 * Intentionally ends in "Suite" so default mvn test runs AllModulesRunnerTest once
 * without double-executing Module 2, while -Dtest=M2RegCatalogSuite runs M2 on demand.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m2_reg_catalog")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.itqa.group48.hooks,com.itqa.group48.steps")
public class M2RegCatalogSuite {
}
