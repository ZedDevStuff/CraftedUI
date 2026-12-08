package dev.zeddevstuff.crafted;

import dev.zeddevstuff.crafted.animation.Easings;
import dev.zeddevstuff.crafted.animation.Engine;
import dev.zeddevstuff.crafted.animation.Interpolator;
import dev.zeddevstuff.crafted.animation.Tween;
import dev.zeddevstuff.crafted.input.events.ClickEvent;
import dev.zeddevstuff.crafted.input.events.IClickEventHandler;
import dev.zeddevstuff.crafted.input.events.ISubmitEventHandler;
import dev.zeddevstuff.crafted.input.events.SubmitEvent;
import dev.zeddevstuff.crafted.mvvm.componentmodel.ObservableCollection;
import dev.zeddevstuff.crafted.mvvm.componentmodel.ObservableObject;
import dev.zeddevstuff.crafted.mvvm.componentmodel.Property;
import dev.zeddevstuff.crafted.parsing.XmlParser;
import dev.zeddevstuff.crafted.platform.IText;
import dev.zeddevstuff.crafted.ui.Toast;
import dev.zeddevstuff.crafted.ui.ToastAnimation;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.ui.elements.Dropdown;
import dev.zeddevstuff.crafted.ui.elements.Input;
import dev.zeddevstuff.crafted.utils.HotReloadable;
import dev.zeddevstuff.crafted.utils.SchemaGenerator;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.nio.file.Path;

public class GalleryScreen extends CraftedScreen
{
	public GalleryScreen()
	{
		super(new UIContext(), HotReloadable.parsesStringInto(
			Path.of(System.getProperty("user.dir"), "..", "src", "common", "main", "resources", "assets", "crafted_ui", "ui", "Gallery.xml"),
			XmlParser::parse, Crafted.defaultInstance().getLoader(Crafted.class).getDocument("/assets/crafted_ui/ui/Gallery.xml").get()), new GalleryViewModel());
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
	{
		((GalleryViewModel) viewModel).updateAnimations(canvas.deltaTime());
		super.render(guiGraphics, mouseX, mouseY, partialTick);
	}

	private static final class GalleryViewModel extends ObservableObject
	{
		public final Property<Boolean> showPrimary = declare(Boolean.class, "showPrimary", true);
		public final Property<Float> animationScale = declare(Float.class, "animationScale", 1f);
		public final Property<ObservableCollection<KeyMappingViewModel>> keymappings = declare("keymappings", createKeymappings());
		public final Property<ObservableCollection<KeyMappingViewModel>> testOptions = declare("testOptions", new ObservableCollection<>());
		public final Property<Dropdown.IStringProvider> keymappingName = declare(Dropdown.IStringProvider.class, "keymappingName",
			value -> value instanceof KeyMappingViewModel keyMapping ? keyMapping.label.get() : String.valueOf(value));
		private final Engine animationEngine = new Engine();
		private Tween<Float> scaleTween;

		private GalleryViewModel()
		{
			playAnimation();
		}

		private void updateAnimations(float deltaTime)
		{
			animationEngine.update(deltaTime);
		}

		private void playAnimation()
		{
			if(scaleTween != null)
				scaleTween.cancel();
			animationScale.set(1f);
			scaleTween = animationEngine.tween(1f, 1.5f, 0.6f, Interpolator.FLOAT, animationScale::set)
				.easing(Easings::easeOutCubic)
				.repeat(1)
				.yoyo(true);
		}

		private final IClickEventHandler exitHandler = handle(IClickEventHandler.class, "exit", this::onExit);
		private void onExit(ClickEvent event)
		{
			Minecraft.getInstance().screen.onClose();
		}
		private final IClickEventHandler copySchemaHandler = handle(IClickEventHandler.class, "copySchema", this::onCopySchema);
		private void onCopySchema(ClickEvent event)
		{
			var schema = SchemaGenerator.generateSchema(Crafted.defaultInstance());
			event.getTarget().ctx.crafted.clipboard.set(schema);
			if(Minecraft.getInstance().screen instanceof CraftedScreen screen)
				screen.showToast(Toast.text(IText.literal("XML schema copied to clipboard!"))
					.anchor(Toast.Anchor.BOTTOM_RIGHT)
                    .flow(Toast.FlowDirection.BOTTOM_TO_TOP)
					.animation(ToastAnimation.SLIDE_FADE_SCALE));
			event.getTarget().ctx.crafted.logger.info("Schema copied to clipboard!");
		}
		private final IClickEventHandler sayHiHandler = handle(IClickEventHandler.class, "sayHi", this::onSayHi);
		private void onSayHi(ClickEvent event)
		{
			event.getTarget().ctx.crafted.logger.info("Hi!");
		}
		private final IClickEventHandler playAnimationHandler = handle(IClickEventHandler.class, "playAnimation", event -> playAnimation());
		private final ISubmitEventHandler printSubmitHandler = handle(ISubmitEventHandler.class, "printSubmit", this::onPrintSubmit);
		private void onPrintSubmit(SubmitEvent event)
		{
			event.getTarget().ctx.crafted.logger.info("Submitted value: '" + event.getTargetAs(Input.class).value.get() + "'");
		}
		private final ISubmitEventHandler printDropdownSubmitHandler = handle(ISubmitEventHandler.class, "printDropdownSubmit", this::onPrintDropdownSubmit);
		private void onPrintDropdownSubmit(SubmitEvent event)
		{
			var dropdown = event.getTargetAs(Dropdown.class);
			var value = dropdown.selectedValue.get();
			var label = value == null ? "null" : dropdown.labelProvider.get().getString(value);
			event.getTarget().ctx.crafted.logger.info("Submitted dropdown value: '" + label + "'");
		}

		private static ObservableCollection<KeyMappingViewModel> createKeymappings()
		{
			var keymappings = new ObservableCollection<KeyMappingViewModel>();
			for(var keyMapping : Minecraft.getInstance().options.keyMappings)
				keymappings.add(new KeyMappingViewModel(keyMapping));
			return keymappings;
		}
	}

	private static final class KeyMappingViewModel extends ObservableObject
	{
		private KeyMapping mapping;
		public final Property<String> label = wrap(String.class, "label", () -> Crafted.defaultInstance().localization.get(mapping.getName()));

		private KeyMappingViewModel(KeyMapping keyMapping)
		{
			this.mapping = keyMapping;
		}
	}

}
