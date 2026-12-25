package com.um.floodwatch.ui.navigation;

import androidx.fragment.app.Fragment;
import com.um.floodwatch.R;
import com.um.floodwatch.ui.alerts.AlertsFragment;
import com.um.floodwatch.ui.map.MapFragment;
import com.um.floodwatch.ui.profile.ProfileFragment;
import com.um.floodwatch.ui.report.ReportIncidentFragment;
import com.um.floodwatch.ui.report.ReportsFragment;

public enum WorkspaceDestination {
    MAP(R.id.nav_map, R.string.map_eyebrow, R.string.map_title, R.string.map_subtitle,
        R.string.map_card_title, R.string.map_card_body, R.drawable.ic_map),
    REPORTS(R.id.nav_reports, R.string.reports_eyebrow, R.string.reports_title, R.string.reports_subtitle,
        R.string.reports_card_title, R.string.reports_card_body, R.drawable.ic_reports),
    INCIDENT(R.id.nav_incident, R.string.incident_eyebrow, R.string.incident_title, R.string.incident_subtitle,
        R.string.incident_card_title, R.string.incident_card_body, R.drawable.ic_incident),
    ALERTS(R.id.nav_alerts, R.string.alerts_eyebrow, R.string.alerts_title, R.string.alerts_subtitle,
        R.string.alerts_card_title, R.string.alerts_card_body, R.drawable.ic_alerts),
    PROFILE(R.id.nav_profile, R.string.profile_eyebrow, R.string.profile_title, R.string.profile_subtitle,
        R.string.profile_card_title, R.string.profile_card_body, R.drawable.ic_profile);

    public final int itemId;
    public final int eyebrow;
    public final int title;
    public final int subtitle;
    public final int cardTitle;
    public final int cardBody;
    public final int icon;

    WorkspaceDestination(int itemId, int eyebrow, int title, int subtitle, int cardTitle, int cardBody, int icon) {
        this.itemId = itemId;
        this.eyebrow = eyebrow;
        this.title = title;
        this.subtitle = subtitle;
        this.cardTitle = cardTitle;
        this.cardBody = cardBody;
        this.icon = icon;
    }

    public static WorkspaceDestination fromItemId(int id) {
        for (WorkspaceDestination destination : values()) {
            if (destination.itemId == id) return destination;
        }
        return null;
    }

    public Fragment createFragment() {
        switch (this) {
            case MAP: return new MapFragment();
            case REPORTS: return new ReportsFragment();
            case INCIDENT: return new ReportIncidentFragment();
            case ALERTS: return new AlertsFragment();
            case PROFILE: return new ProfileFragment();
            default: throw new IllegalStateException("Unsupported destination");
        }
    }
}