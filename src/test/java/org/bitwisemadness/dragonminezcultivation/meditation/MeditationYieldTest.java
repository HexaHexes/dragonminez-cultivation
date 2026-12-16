package org.bitwisemadness.dragonminezcultivation.meditation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield.Focus;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield.FocusKind;
import org.bitwisemadness.dragonminezcultivation.meditation.MeditationYield.SiteFactors;
import org.bitwisemadness.dragonminezcultivation.realm.Track;
import org.junit.jupiter.api.Test;

/**
 * Unit suite for the meditation payout's pure math (cultivation#6 M2a):
 * the stage curve, the yield composition and the focus id parser. No
 * Minecraft runtime - these grade the exact functions the redirect calls.
 */
class MeditationYieldTest {

    private static final double EPSILON = 1.0E-9D;

    @Test
    void stageFactorClimbsFromOneToTheTopFactor() {
        assertEquals(1.0D, MeditationYield.stageFactor(0, 2.0D), EPSILON,
                "Calm must sit at 1.0");
        assertEquals(2.0D, MeditationYield.stageFactor(4, 2.0D), EPSILON,
                "Transcendent must reach the top factor");
        double previous = 1.0D;
        for (int stage = 0; stage < MeditationYield.STAGE_COUNT; stage++) {
            double factor = MeditationYield.stageFactor(stage, 3.0D);
            if (factor < previous) {
                throw new IllegalStateException("stage factor must never drop");
            }
            previous = factor;
        }
        assertEquals(1.0D, MeditationYield.stageFactor(-3, 2.0D), EPSILON,
                "stages below the ladder clamp to Calm");
        assertEquals(2.0D, MeditationYield.stageFactor(99, 2.0D), EPSILON,
                "stages above the ladder clamp to Transcendent");
        assertEquals(1.0D, MeditationYield.stageFactor(4, 0.5D), EPSILON,
                "a top factor below 1.0 floors at a flat 1.0");
    }

    @Test
    void composeMultipliesEveryTermAndCollapsesOnZeroBase() {
        assertEquals(20.0D,
                MeditationYield.compose(2.0D, 4, 2.0D, 1.5D, 2.0D,
                        SiteFactors.NEUTRAL),
                EPSILON,
                "base x stage 2.0 x (1 + group 1.5) x place 2.0 must be 20");
        assertEquals(0.0D,
                MeditationYield.compose(0.0D, 4, 2.0D, 1.0D, 1.0D,
                        SiteFactors.NEUTRAL),
                EPSILON,
                "a zero base disables the rate side of the stream");
        assertEquals(1.0D,
                MeditationYield.compose(1.0D, 0, 2.0D, -1.0D, 1.0D,
                        SiteFactors.NEUTRAL),
                EPSILON,
                "a negative group bonus floors at no bonus (Sparking's max(0, g))");
        assertEquals(0.05D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        SiteFactors.NEUTRAL),
                EPSILON,
                "a solo sit at Calm with no place pays the base exactly");
    }

    @Test
    void composeFoldsInTheFengShuiScore() {
        assertEquals(0.10D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(2.0D, 1.0D, 0.0D)),
                EPSILON,
                "a perfect feng-shui score doubles the neutral site's yield");
        assertEquals(0.05D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        SiteFactors.NEUTRAL),
                EPSILON,
                "a neutral site (exactly 1.0) must change nothing");
        assertEquals(0.0D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(0.0D, 1.0D, 0.0D)),
                EPSILON,
                "a clamped-to-zero site factor collapses the cycle");
        assertEquals(0.0D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(-1.0D, 1.0D, 0.0D)),
                EPSILON,
                "a negative site factor floors at no yield (max(0, site))");
    }

    @Test
    void composeFoldsTheLeyTermsIndependently() {
        // The purity rate multiplies the chain (0.5 purity at the
        // default 0.5 scale = 1.5x on the neutral product).
        assertEquals(0.075D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(1.0D, 1.5D, 0.0D)),
                EPSILON,
                "the ley rate must scale the feng-shui chain");
        // The draw is additive energy, not a rate: it lands on top of
        // the chain and never multiplies it.
        assertEquals(0.35D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(1.0D, 1.0D, 0.3D)),
                EPSILON,
                "the ley draw must add, not multiply");
        assertEquals(0.375D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(1.0D, 1.5D, 0.3D)),
                EPSILON,
                "rate and draw must fold together without interacting");
        // The neutral site keeps today's numbers exactly.
        assertEquals(0.05D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        SiteFactors.NEUTRAL),
                EPSILON,
                "the neutral site must be the pre-ley yield");
        // Floors: a negative rate collapses the chain exactly like a
        // negative feng-shui score, a negative draw floors at zero.
        assertEquals(0.0D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(1.0D, -1.0D, 0.0D)),
                EPSILON,
                "a negative ley rate collapses the chain (max(0, rate))");
        assertEquals(0.075D,
                MeditationYield.compose(0.05D, 0, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(1.0D, 1.5D, -1.0D)),
                EPSILON,
                "a negative ley draw floors at 0 instead of subtracting");
        // The additive draw is energy already paid for out of the pool,
        // so it survives a zero base (the disable knob for the whole
        // stream is ley.enabled=false / drawAmount=0).
        assertEquals(0.3D,
                MeditationYield.compose(0.0D, 4, 2.0D, 0.0D, 1.0D,
                        new SiteFactors(1.0D, 1.5D, 0.3D)),
                EPSILON,
                "a zero base collapses the chain but not the paid draw");
    }

    @Test
    void focusParserDefaultsToTheQiSit() {
        Focus bare = MeditationYield.parseFocus("realm");
        assertEquals(FocusKind.REALM, bare.kind());
        assertEquals(Track.ENERGY, bare.track(), "the default dantian is the qi sit");
        Focus nul = MeditationYield.parseFocus(null);
        assertEquals(FocusKind.REALM, nul.kind());
        assertEquals(Track.ENERGY, nul.track(), "a null focus reads as the default");
        Focus named = MeditationYield.parseFocus("realm:physical");
        assertEquals(FocusKind.REALM, named.kind());
        assertEquals(Track.PHYSICAL, named.track());
        Focus stale = MeditationYield.parseFocus("realm:banana");
        assertEquals(Track.ENERGY, stale.track(),
                "a stale track token falls back instead of locking the stream");
    }

    @Test
    void focusParserRecognizesTheUnbuiltKinds() {
        Focus aspect = MeditationYield.parseFocus("aspect:hp");
        assertEquals(FocusKind.ASPECT, aspect.kind());
        assertEquals("hp", aspect.target());
        assertNull(aspect.track(), "aspect targets are not track-scoped");
        Focus group = MeditationYield.parseFocus("group:hp_regen");
        assertEquals(FocusKind.GROUP, group.kind());
        assertEquals("hp_regen", group.target());
        Focus general = MeditationYield.parseFocus("general");
        assertEquals(FocusKind.GENERAL, general.kind());
    }

    @Test
    void focusLabelFormatsEveryKind() {
        assertEquals("Ki Path", MeditationYield.focusLabel("realm"),
                "the default sit labels its dantian");
        assertEquals("Body Path", MeditationYield.focusLabel("realm:physical"),
                "a named dantian capitalizes");
        assertEquals("Spirit Path", MeditationYield.focusLabel("realm:spiritual"));
        assertEquals("hp", MeditationYield.focusLabel("aspect:hp"),
                "an aspect shows its raw target");
        assertEquals("hp_regen", MeditationYield.focusLabel("group:hp_regen"));
        assertEquals("general", MeditationYield.focusLabel("general"),
                "the general focus shows its kind");
    }

    @Test
    void focusParserKnowsTheSelectorKinds() {
        Focus research = MeditationYield.parseFocus("research:pills");
        assertEquals(FocusKind.RESEARCH, research.kind());
        assertEquals("pills", research.target());
        assertNull(research.track(), "research is not track-scoped");
        assertEquals(FocusKind.FORM, MeditationYield.parseFocus("form").kind());
        assertEquals(FocusKind.INFUSION,
                MeditationYield.parseFocus("infusion").kind());
    }

    @Test
    void focusLabelFormatsTheSelectorKinds() {
        assertEquals("Pills", MeditationYield.focusLabel("research:pills"),
                "a research focus capitalizes its family");
        assertEquals("Form Mastery", MeditationYield.focusLabel("form"));
        assertEquals("Infusion", MeditationYield.focusLabel("infusion"));
    }
}
