package com.example.Japp.user.util;

import com.example.Japp.network.models.Project;
import com.google.gson.Gson;
import org.junit.Test;
import static org.junit.Assert.*;

public class TripActionPolicyTest {
    private Project project(String state, String role) {
        return new Gson().fromJson("{\"status\":\""+state+"\",\"leaderAccountId\":3,\"ownerAccountId\":1,\"viewerRole\":\""+role+"\"}",Project.class);
    }
    @Test public void onlyAssignedLeaderCanAdvanceSequentially() {
        assertEquals("IN_PROGRESS",TripActionPolicy.nextStatus(project("CONFIRMED","LEADER"),3));
        assertEquals("DONE",TripActionPolicy.nextStatus(project("IN_PROGRESS","LEADER"),3));
        for(String state:new String[]{"OPEN","DONE","CANCELLED"}) assertNull(TripActionPolicy.nextStatus(project(state,"LEADER"),3));
        assertNull(TripActionPolicy.nextStatus(project("CONFIRMED","PUBLISHER"),1));
    }
    @Test public void reviewsRequireCompletedTripAndMembershipAndCannotTargetSelf() {
        assertTrue(TripActionPolicy.canReview(project("DONE","PARTICIPANT"),2));
        assertTrue(TripActionPolicy.canReview(project("DONE","PUBLISHER"),1));
        assertFalse(TripActionPolicy.canReview(project("DONE","LEADER"),3));
        assertFalse(TripActionPolicy.canReview(project("DONE","VISITOR"),2));
        assertFalse(TripActionPolicy.canReview(project("IN_PROGRESS","PARTICIPANT"),2));
        Project p=project("DONE","PARTICIPANT"); p.setLeaderAccountId(null);
        assertFalse(TripActionPolicy.canReview(p,2));
    }
}
