//? if forge {
package org.bitwisemadness.dragonminezcultivation.mixin.wish;

import com.dragonminez.common.wish.Wish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The reads the A31 text rewrite needs. Wish's name/description are
 * private final with no non-recursive getter (getName is the very
 * method being injected into), so the generated accessors read the
 * real fields - a plain {@code @Shadow} field with an initializer
 * merged badly and made every name read null.
 */
@Mixin(value = Wish.class, remap = false)
public interface WishTextAccessors {

    /**
     * @return the wish's raw name translation key (may be null on
     *         DMZ's generated world-config wishes)
     */
    @Accessor("name")
    String cultivation$name();

    /**
     * @return the wish's raw description translation key (may be null)
     */
    @Accessor("description")
    String cultivation$description();
}
//?}
