package org.bitwisemadness.dragonminezcultivation.storage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit suite for the spatial backpack's slot-lock predicates (canon
 * line 10): which slots lock at a stamped current_* value, how an
 * unstamped bag stays vanilla, and the never-truncate side of the
 * contract - the lock is a boolean over indices, so nothing is resized
 * or dropped. No Minecraft types: these grade the exact functions the
 * SBP mixins call.
 */
class BackpackSlotLockTest {

    @Test
    void inventoryLocksAtAndAboveTheStampedCurrentStorage() {
        // A bag stamped current_storage = 12: 0..11 stay usable...
        assertFalse(BackpackSlotLock.inventorySlotLocked(0, 12),
                "the first slot must stay open");
        assertFalse(BackpackSlotLock.inventorySlotLocked(11, 12),
                "the last slot below current_storage stays open");
        // ...and every slot at or above the stamp refuses insertion.
        assertTrue(BackpackSlotLock.inventorySlotLocked(12, 12),
                "the stamp boundary itself locks");
        assertTrue(BackpackSlotLock.inventorySlotLocked(26, 12),
                "slots above the stamp lock");
    }

    @Test
    void unstampedBagsBehaveVanilla() {
        // No stamp (UNSTAMPED = -1) or a missing key read as -1: no lock.
        assertFalse(BackpackSlotLock.inventorySlotLocked(
                26, BackpackSlotLock.UNSTAMPED),
                "an unstamped bag must never lock a slot");
        assertFalse(BackpackSlotLock.inventorySlotLocked(
                0, BackpackSlotLock.UNSTAMPED),
                "an unstamped bag stays fully open at slot 0");
        assertFalse(BackpackSlotLock.upgradeSlotLocked(
                0, BackpackSlotLock.UNSTAMPED),
                "unstamped upgrade slots stay open too");
    }

    @Test
    void currentZeroLocksEverythingButNeverNegativeValues() {
        // A pathological zero stamp locks the whole bag...
        assertTrue(BackpackSlotLock.inventorySlotLocked(0, 0),
                "current_storage 0 locks even the first slot");
        // ...while negative garbage (never a stamp M4b writes) reads as
        // no lock rather than locking the world.
        assertFalse(BackpackSlotLock.inventorySlotLocked(0, -7),
                "negative values must not lock slots");
        assertFalse(BackpackSlotLock.upgradeSlotLocked(0, -7),
                "negative upgrade values must not lock slots");
    }

    @Test
    void upgradeLockMirrorsTheInventoryRule() {
        assertFalse(BackpackSlotLock.upgradeSlotLocked(0, 1),
                "the one unlocked upgrade slot stays open");
        assertTrue(BackpackSlotLock.upgradeSlotLocked(1, 1),
                "the upgrade slot at the stamp boundary locks");
        assertTrue(BackpackSlotLock.upgradeSlotLocked(6, 3),
                "upgrade slots above the stamp lock");
    }

    @Test
    void configCeilingShapeKeepsCurrentBelowMax() {
        // M4b stamps max <= config (CultivationConfig.backpackMaxStorage)
        // and current below max; the lock must then agree with current.
        int configCeiling = 27;
        int stampedMax = Math.min(27, configCeiling);
        int stampedCurrent = 9;
        assertTrue(stampedCurrent <= stampedMax,
                "the stamp keeps current at or below max");
        assertFalse(BackpackSlotLock.inventorySlotLocked(
                stampedCurrent - 1, stampedCurrent),
                "growth up to the stamp unlocks one more slot");
        assertTrue(BackpackSlotLock.inventorySlotLocked(
                stampedCurrent, stampedCurrent),
                "growth never unlocks past the stamped current");
    }
}
