package dev.mnafix;

import com.mojang.datafixers.util.Pair;
import org.joml.Vector2i;

/**
 * Corrected quick-move SPEC ranges for the Magichem menus whose
 * {@code addSlot} order does not match the handler-slot order the
 * SPEC expressions assume (guest1, card 0my37fgzj535i5a2t5x1e5w2g1a6l).
 *
 * <p>All ranges are half-open {@code [min, max)} — that is how
 * {@code InventoryHelper.isInRange} / {@code moveItemStackTo} treat
 * them (verified from the 0.5.2 source). Menu indices are
 * {@code 36 + addSlot position} (player inventory occupies 0-35).
 *
 * <p>Verified against magichem-0.5.2.jar
 * (SHA-256 391ff5d6bc46686fce285f98eec807ed65c77910feec170af54b5390be81d053):
 * {@code CentrifugeMenu} static init holds DIRSPEC 36, FROM (37,40),
 * CONTAINER (36, (40,49)); {@code FuseryMenu}/{@code GrandFuseryMenu}
 * constructors hold DIRSPEC 56, FROM (37,47), CONTAINER (36, (47,56));
 * {@code EldrinOrreryMenu} holds FROM (36,41). The values below are
 * the corrected counterparts.
 *
 * <ul>
 *   <li>Centrifuge: addSlot is bottle(handler 13) -&gt; 36,
 *       bottle-output(0) -&gt; 37, input(1-3) -&gt; 38-40,
 *       output(4-12) -&gt; 41-49. Old FROM (37,40) missed input3 (40)
 *       and included bottle-output (37); old CONTAINER range (40,49)
 *       included input3 and missed output9 (49). DIRSPEC (36) already
 *       points at the bottle slot and is left unchanged.</li>
 *   <li>Fusery / GrandFusery: addSlot is bottle(handler 20) -&gt; 36,
 *       bottle-output(0) -&gt; 37, input(1-10) -&gt; 38-47,
 *       output(11-19) -&gt; 48-56. Old DIRSPEC 36+20=56 pointed at
 *       output9, old FROM (37,47) missed input10 (47), old CONTAINER
 *       range (47,56) included input10 and missed output9 (56).</li>
 *   <li>EldrinOrrery: addSlot is SOLAR/LUNAR/SIDEREAL input -&gt; 36-38,
 *       same outputs -&gt; 39-41, FIRMAMENT/REALM input -&gt; 42-43,
 *       same outputs -&gt; 44-45. Old FROM (36,41) included the
 *       SOLAR/LUNAR outputs (39-40) and missed the FIRMAMENT/REALM
 *       inputs (42-43). Inputs are non-contiguous, so the fix is two
 *       ranges. DIRSPEC / SPEC_CONTAINER are null here and untouched.</li>
 * </ul>
 *
 * <p>The CONTAINER first element (36) is the bottle-count slot used
 * for the bottle-gate limiting read; menu 36 is the bottle slot in
 * both Centrifuge and Fusery, so it stays 36.
 */
public final class QuickMoveSpec {

    private QuickMoveSpec() {
    }

    /** Player-inventory range, used as the fallback spec. */
    public static final Vector2i PLAYER_INVENTORY = new Vector2i(0, 36);

    // ---- Centrifuge (menu 36=bottle, 37=bottle-output, 38-40=input, 41-49=output) ----

    /** FROM (38,41): input1-3 only; old (37,40) missed input3 and included bottle-output. */
    public static Vector2i[] centrifugeFromInventory() {
        return new Vector2i[]{new Vector2i(38, 41), new Vector2i(0, 36)};
    }

    /** CONTAINER (36, (41,50)): bottle-count slot 36, output1-9; old range (40,49) missed output9. */
    public static Pair<Integer, Vector2i> centrifugeContainer() {
        return new Pair<>(36, new Vector2i(41, 50));
    }

    // ---- Fusery / GrandFusery (menu 36=bottle, 37=bottle-output, 38-47=input, 48-56=output) ----

    /**
     * DIRSPEC bottle target menu slot: 36 (bottle slot); old 36+20=56
     * pointed at output9. Kept as a plain int so the value is testable
     * without loading {@code Items} (whose static init needs the game
     * bootstrap); the mixins build the {@code Pair} with
     * {@code Items.GLASS_BOTTLE} at runtime.
     */
    public static final int FUSERY_DIR_SPEC_BOTTLE_SLOT = 36;

    /** FROM (38,48): input1-10 only; old (37,47) missed input10 and included bottle-output. */
    public static Vector2i[] fuseryFromInventory() {
        return new Vector2i[]{new Vector2i(38, 48), new Vector2i(0, 36)};
    }

    /** CONTAINER (36, (48,57)): bottle-count slot 36, output1-9; old range (47,56) missed output9. */
    public static Pair<Integer, Vector2i> fuseryContainer() {
        return new Pair<>(36, new Vector2i(48, 57));
    }

    // ---- EldrinOrrery (menu 36-38=input, 39-41=output, 42-43=input, 44-45=output) ----

    /**
     * FROM [(36,39),(42,44)]: the five input slots only.
     * Old (36,41) included SOLAR/LUNAR outputs (39-40) and missed
     * FIRMAMENT/REALM inputs (42-43).
     */
    public static Vector2i[] orreryFromInventory() {
        return new Vector2i[]{new Vector2i(36, 39), new Vector2i(42, 44), new Vector2i(0, 36)};
    }
}
