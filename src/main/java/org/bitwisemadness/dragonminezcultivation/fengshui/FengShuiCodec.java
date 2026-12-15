//? if forge {
package org.bitwisemadness.dragonminezcultivation.fengshui;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The two feng-shui datapack codecs: {@code fengshui/elements.json}
 * (the five-elements rows) and {@code fengshui/site.json} (the form/
 * light weights). The row records themselves stay pure so the unit
 * suite can build them without a Minecraft runtime - only this class
 * carries DFU, mirroring how {@code TrickleRow} holds the trickle
 * codec (decision 9's datagen-owned table shape).
 */
public final class FengShuiCodec {

    private FengShuiCodec() {
    }

    /** One element's {@code weight}/{@code cap}/{@code blocks} row. */
    public static final Codec<FengShuiElements.ElementRow> ELEMENT_ROW =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.DOUBLE.fieldOf("weight")
                            .forGetter(FengShuiElements.ElementRow::weight),
                    Codec.DOUBLE.fieldOf("cap")
                            .forGetter(FengShuiElements.ElementRow::cap),
                    Codec.STRING.listOf().fieldOf("blocks")
                            .forGetter(FengShuiElements.ElementRow::blocks)
            ).apply(instance, FengShuiElements.ElementRow::new));

    /** The {@code fengshui/elements.json} row. */
    public static final Codec<FengShuiElements> ELEMENTS =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.INT.fieldOf("minCount")
                            .forGetter(FengShuiElements::minCount),
                    Codec.DOUBLE.fieldOf("monocultureFactor")
                            .forGetter(FengShuiElements::monocultureFactor),
                    Codec.unboundedMap(Codec.STRING, ELEMENT_ROW)
                            .fieldOf("elements")
                            .forGetter(FengShuiElements::elements)
            ).apply(instance, FengShuiElements::new));

    /** The {@code fengshui/site.json} row. */
    public static final Codec<FengShuiTerms> TERMS =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.DOUBLE.fieldOf("backing")
                            .forGetter(FengShuiTerms::backing),
                    Codec.DOUBLE.fieldOf("openView")
                            .forGetter(FengShuiTerms::openView),
                    Codec.DOUBLE.fieldOf("waterFront")
                            .forGetter(FengShuiTerms::waterFront),
                    Codec.DOUBLE.fieldOf("waterBelow")
                            .forGetter(FengShuiTerms::waterBelow),
                    Codec.DOUBLE.fieldOf("sky")
                            .forGetter(FengShuiTerms::sky),
                    Codec.DOUBLE.fieldOf("daylight")
                            .forGetter(FengShuiTerms::daylight),
                    Codec.INT.fieldOf("backingDepth")
                            .forGetter(FengShuiTerms::backingDepth),
                    Codec.INT.fieldOf("viewReach")
                            .forGetter(FengShuiTerms::viewReach),
                    Codec.INT.fieldOf("waterReach")
                            .forGetter(FengShuiTerms::waterReach),
                    Codec.INT.fieldOf("waterDepth")
                            .forGetter(FengShuiTerms::waterDepth)
            ).apply(instance, FengShuiTerms::new));
}
//?}
