package com.itqa.group48.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * JUnit 5 suite executing all Module 5 (User Administration, Dashboard & Health) API and UI scenarios.
 * Ends in "Suite" so AllModulesRunnerTest executes it without double-running during default mvn test.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m5_users_dash")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.itqa.group48.hooks,com.itqa.group48.steps")
public class M5UsersDashSuite {
}
