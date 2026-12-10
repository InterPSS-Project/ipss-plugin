package org.interpss.threePhase;

/**
 * Marker class for the {@code ipss.plugin.3phase} compatibility coordinate.
 * Keeps the module a non-empty JAR so multi-phase Maven invocations
 * ({@code package} then {@code install}) do not fail attaching a second primary artifact.
 */
public final class CompatibilityArtifact {
    private CompatibilityArtifact() {}
}
