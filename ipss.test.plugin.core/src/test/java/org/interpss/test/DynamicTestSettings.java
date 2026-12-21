package org.interpss.test;

/** Shared inputs, optional evidence directories and Core artifact pin for dynamic tests. */
public final class DynamicTestSettings {
    public static final TestConfig CONFIG =
            TestConfig.load("/test-config/ipss.test.plugin.core.json", "DynamicTestSettings");

    private DynamicTestSettings() {}
}
