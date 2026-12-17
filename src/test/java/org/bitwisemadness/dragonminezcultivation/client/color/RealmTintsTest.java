package org.bitwisemadness.dragonminezcultivation.client.color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.junit.jupiter.api.Test;

/**
 * The per-path realm palettes, grade intensity and the layer1 grade
 * ramp (canons A34-A36, A48, A50.1): twelve distinct colours per
 * path, the three paths never share a colour at the same realm,
 * grades 1-9 ramp layer0's intensity from 75% to a neutral-full
 * 100% (the A48-flagged curve), and layer1 wears nine distinct
 * silver-to-gold grade colours (the A50-flagged ramp).
 */
class RealmTintsTest {

    private static final Track[] PATHS = {
        Track.PHYSICAL, Track.ENERGY, Track.SPIRITUAL
    };

    @Test
    void everyPathHasTwelveDistinctRealmColors() {
        for (Track path : PATHS) {
            Set<Integer> seen = new HashSet<>();
            for (int realm = 1; realm <= RealmTints.REALM_MAX; realm++) {
                seen.add(RealmTints.getRealmColor(path, realm));
            }
            assertEquals(RealmTints.REALM_MAX, seen.size(),
                    path + " must show twelve distinct realm colours");
        }
    }

    @Test
    void theThreePathsNeverShareAColorAtTheSameRealm() {
        for (int realm = 1; realm <= RealmTints.REALM_MAX; realm++) {
            int physical = RealmTints.getRealmColor(Track.PHYSICAL, realm);
            int energy = RealmTints.getRealmColor(Track.ENERGY, realm);
            int spiritual = RealmTints.getRealmColor(Track.SPIRITUAL, realm);
            assertNotEquals(physical, energy, "realm " + realm + " physical vs energy");
            assertNotEquals(energy, spiritual, "realm " + realm + " energy vs spiritual");
            assertNotEquals(physical, spiritual, "realm " + realm + " physical vs spiritual");
        }
    }

    @Test
    void gradeRampsIntensityMonotonicallyToFullAtNine() {
        for (Track path : PATHS) {
            int base = RealmTints.getRealmColor(path, 6);
            int previous = -1;
            for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
                int colored = RealmTints.getRealmColor(path, 6, grade);
                assertTrue(colored != previous,
                        path + " grade " + grade + " must differ from the step below");
                previous = colored;
            }
            assertEquals(base, RealmTints.getRealmColor(path, 6, RealmTints.GRADE_MAX),
                    path + " grade 9 must read the full base colour");
            assertEquals(base, RealmTints.getRealmColor(path, 6, 0),
                    "an unstamped grade stays neutral");
            assertEquals(base, RealmTints.getRealmColor(path, 6, -4),
                    "a bad grade stamp clamps to neutral, never crashes");
            assertEquals(RealmTints.getRealmColor(path, 6, RealmTints.GRADE_MAX),
                    RealmTints.getRealmColor(path, 6, 99),
                    "overflow clamps to the full-intensity colour");
        }
    }

    @Test
    void realmEdgesClampIntoTheLadder() {
        for (Track path : PATHS) {
            int first = RealmTints.getRealmColor(path, 1);
            int last = RealmTints.getRealmColor(path, RealmTints.REALM_MAX);
            assertEquals(first, RealmTints.getRealmColor(path, 0),
                    "unstamped realm 0 reads the first colour");
            assertEquals(first, RealmTints.getRealmColor(path, -3),
                    "a bad realm stamp clamps low, never crashes");
            assertEquals(last, RealmTints.getRealmColor(path, 99),
                    "overflow clamps to the twelfth colour");
        }
    }

    @Test
    void layer1GradeRampClimbsSilverToGold() {
        Set<Integer> seen = new HashSet<>();
        int previous = -1;
        for (int grade = 1; grade <= RealmTints.GRADE_MAX; grade++) {
            int color = RealmTints.getGradeColor(grade);
            seen.add(color);
            assertTrue(color != previous,
                    "grade " + grade + " must differ from the step below");
            previous = color;
        }
        assertEquals(RealmTints.GRADE_MAX, seen.size(),
                "nine distinct grade colours");
        assertEquals(RealmTints.getGradeColor(1), RealmTints.getGradeColor(0),
                "an unstamped grade clamps to the ramp floor");
        assertEquals(RealmTints.getGradeColor(1), RealmTints.getGradeColor(-4),
                "a bad grade stamp clamps low, never crashes");
        assertEquals(RealmTints.getGradeColor(RealmTints.GRADE_MAX),
                RealmTints.getGradeColor(99),
                "overflow clamps to the ramp ceiling");
    }
}
