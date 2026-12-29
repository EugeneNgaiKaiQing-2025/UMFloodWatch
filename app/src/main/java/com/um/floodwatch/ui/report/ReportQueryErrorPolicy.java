package com.um.floodwatch.ui.report;

/** Keeps authorization failures distinct from transient report-loading failures. */
public final class ReportQueryErrorPolicy {
    public enum Category { ACCESS_DENIED, NETWORK_OR_SERVICE }

    private ReportQueryErrorPolicy() {}

    public static Category classify(String codeName) {
        if ("PERMISSION_DENIED".equals(codeName) || "UNAUTHENTICATED".equals(codeName)) {
            return Category.ACCESS_DENIED;
        }
        return Category.NETWORK_OR_SERVICE;
    }
}
