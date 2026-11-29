package com.example.Japp;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class RoleDistinctionUiTest {

    private String readProjectFile(String relativePath) throws Exception {
        Path projectRoot = Paths.get(System.getProperty("user.dir")).getParent();
        return new String(Files.readAllBytes(projectRoot.resolve(relativePath)), StandardCharsets.UTF_8);
    }

    @Test
    public void bottomNavigationBarsAlwaysShowLabelsWithDistinctRoleColors() throws Exception {
        String userMain = readProjectFile("app/src/main/res/layout/user_activity_main.xml");
        String leaderMain = readProjectFile("app/src/main/res/layout/leader_activity_main.xml");

        assertTrue(userMain.contains("app:labelVisibilityMode=\"labeled\""));
        assertTrue(userMain.contains("@color/user_bottom_nav_color"));

        assertTrue(leaderMain.contains("app:labelVisibilityMode=\"labeled\""));
        assertTrue(leaderMain.contains("@color/leader_bottom_nav_color"));
        assertTrue(leaderMain.contains("@+id/leaderNavDivider"));
        assertTrue(!leaderMain.contains("@+id/leaderModeBanner"));
    }

    @Test
    public void profileScreensShowExplicitRoleBadgesAndActionSwitchLabels() throws Exception {
        String userProfile = readProjectFile("app/src/main/res/layout/user_fragment_profile.xml");
        String leaderProfile = readProjectFile("app/src/main/res/layout/leader_fragment_profile.xml");

        assertTrue(userProfile.contains("@+id/txtUserModeBadge"));
        assertTrue(userProfile.contains("@string/mode_switch_to_leader"));

        assertTrue(leaderProfile.contains("@+id/txtLeaderModeBadge"));
        assertTrue(leaderProfile.contains("@string/mode_switch_to_user"));
        assertTrue(leaderProfile.contains("@color/leader_surface"));
    }

    @Test
    public void leaderActivitiesApplyDedicatedLeaderTheme() throws Exception {
        String manifest = readProjectFile("app/src/main/AndroidManifest.xml");
        assertTrue(manifest.contains("android:name=\".leader.LeaderMainActivity\""));
        assertTrue(manifest.contains("android:theme=\"@style/AppTheme.Leader\""));
    }
}
