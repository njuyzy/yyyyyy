package com.example.Japp.user.util;

import com.example.Japp.network.models.Project;

/** UI eligibility only; API authorization is authoritative. */
public final class TripActionPolicy {
    private TripActionPolicy() {}
    public static String nextStatus(Project p, int me) {
        if (me <= 0 || p.getLeaderAccountId() == null || p.getLeaderAccountId() != me) return null;
        String status = ProjectUiHelper.normalizeStatus(p.getStatus());
        if ("CONFIRMED".equals(status)) return "IN_PROGRESS";
        if ("IN_PROGRESS".equals(status)) return "DONE";
        return null;
    }
    public static boolean canReview(Project p, int me) {
        return me > 0 && "DONE".equals(ProjectUiHelper.normalizeStatus(p.getStatus()))
                && p.getLeaderAccountId() != null && p.getLeaderAccountId() > 0 && p.getLeaderAccountId() != me
                && (p.getOwnerAccountId() == me || "PARTICIPANT".equalsIgnoreCase(p.getViewerRole()));
    }
}
