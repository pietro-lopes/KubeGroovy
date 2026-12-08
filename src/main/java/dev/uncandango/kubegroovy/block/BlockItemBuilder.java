package dev.uncandango.kubegroovy.block;

import dev.uncandango.kubegroovy.client.LangKubeEvent;
import dev.uncandango.kubegroovy.generator.KubeAssetGenerator;
import dev.uncandango.kubegroovy.item.ItemBuilder;
import dev.uncandango.kubegroovy.script.annotations.HideFromGY;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

public class BlockItemBuilder extends ItemBuilder {
	protected final BlockBuilder blockBuilder;

	public BlockItemBuilder(BlockBuilder b, Identifier i) {
		super(i);
		this.blockBuilder = b;
	}

	@HideFromGY
	public final BlockBuilder kgy$getBlockBuilder() {
		return blockBuilder;
	}

	@Override
	public Item createObject() {
		return new BlockItem(blockBuilder.get(),
			createItemProperties()
				.overrideDescription(blockBuilder.getBuilderTranslationKey())
		);
	}

	@Override
	public String getTranslationKeyGroup() {
		return "block";
	}

	@Override
	public void generateAssets(KubeAssetGenerator generator) {
	}

	@Override
	public void generateLang(LangKubeEvent lang) {
		// Allow subclasses such as SeedItemBuilder to generate language entries while suppressing the base
		// BlockItemBuilder path.
		if (getClass() != BlockItemBuilder.class) {
			super.generateLang(lang);
		}
	}
}
