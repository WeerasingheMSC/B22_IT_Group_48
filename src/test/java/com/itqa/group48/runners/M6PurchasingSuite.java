package com.itqa.group48.runners;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * JUnit 5 suite for running Module 6 (Client Purchasing) API and UI scenarios.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features/m6_purchasing")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.itqa.group48.hooks,com.itqa.group48.steps")
public class M6PurchasingSuite {
}
