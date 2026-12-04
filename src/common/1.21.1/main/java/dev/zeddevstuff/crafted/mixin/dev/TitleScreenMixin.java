package dev.zeddevstuff.crafted.mixin.dev;

import dev.zeddevstuff.crafted.CraftedPortal;
import dev.zeddevstuff.crafted.GalleryScreen;
import dev.zeddevstuff.crafted.input.events.ClickEvent;
import dev.zeddevstuff.crafted.input.events.IClickEventHandler;
import dev.zeddevstuff.crafted.types.Rect;
import dev.zeddevstuff.crafted.ui.UIContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen
{
	private UIContext ctx;
	protected TitleScreenMixin(Component component)
	{
		super(component);
	}

	@Inject(method = "init", at = @At("TAIL"))
	public void init(CallbackInfo ci)
	{
		if(ctx == null)
		{
			ctx = new UIContext();
			ctx.registerHandler(IClickEventHandler.class, "openGallery", this::crafted$galleryButtonPressed);
		}
		this.addRenderableWidget(new CraftedPortal(
			Rect.posAndSize(20, this.height - 40, 20, 20),
			ctx,
			"""
				<Crafted treeRenderer="crafted" title="Gallery Portal">
					<Button onClick="openGallery" size="20">C</Button>
				</Crafted>
				"""));
	}

	@Unique
	private void crafted$galleryButtonPressed(ClickEvent event)
	{
		minecraft.setScreen(new GalleryScreen());
	}


}
