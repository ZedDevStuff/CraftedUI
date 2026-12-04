package dev.zeddevstuff.crafted;

import dev.zeddevstuff.crafted.input.events.ClickEvent;
import dev.zeddevstuff.crafted.input.events.IClickEventHandler;
import dev.zeddevstuff.crafted.input.events.ISubmitEventHandler;
import dev.zeddevstuff.crafted.input.events.SubmitEvent;
import dev.zeddevstuff.crafted.parsing.XmlParser;
import dev.zeddevstuff.crafted.ui.BindingExtractor;
import dev.zeddevstuff.crafted.ui.BindingScope;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.ui.elements.*;
import dev.zeddevstuff.crafted.utils.HotReloadable;
import dev.zeddevstuff.crafted.utils.SchemaGenerator;
import dev.zeddevstuff.crafted.utils.TypedList;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.List;

public class GalleryScreen extends CraftedScreen
{
	private final TypedList<KeyMapping> keymappings = $var("keymappings", new TypedList<>(KeyMapping.class, List.of(Minecraft.getInstance().options.keyMappings)));
	private final Dropdown.IStringProvider keymappingName = $var(Dropdown.IStringProvider.class, "keymappingName", value -> value instanceof KeyMapping km ? context.crafted.localization.get(km.getName()) : value.toString());
	public GalleryScreen()
	{
		super(new UIContext(), HotReloadable.parsesStringInto(
			Path.of(System.getProperty("user.dir"), "..", "src", "common", "main", "resources", "assets", "crafted_ui", "ui", "Gallery.xml"),
			XmlParser::parse, Crafted.defaultInstance().getLoader(Crafted.class).getDocument("/assets/crafted_ui/ui/Gallery.xml").get()));
	}

	private final IClickEventHandler exitHandler = $handler(IClickEventHandler.class, "exit", this::onExit);
	private void onExit(ClickEvent event)
	{
		this.minecraft.screen.onClose();
	}
	private final IClickEventHandler copySchemaHandler = $handler(IClickEventHandler.class, "copySchema", this::onCopySchema);
	private void onCopySchema(ClickEvent event)
	{
		var schema = SchemaGenerator.generateSchema(Crafted.defaultInstance());
		event.getTarget().ctx.crafted.clipboard.set(schema);
		context.crafted.logger.info("Schema copied to clipboard!");
	}

	private final IClickEventHandler sayHiHandler = $handler(IClickEventHandler.class, "sayHi", this::onSayHi);
	private void onSayHi(ClickEvent event)
	{
		context.crafted.logger.info("Hi!");
	}
	private final ISubmitEventHandler printSubmitHandler = $handler(ISubmitEventHandler.class, "printSubmit", this::onPrintSubmit);
	private void onPrintSubmit(SubmitEvent event)
	{
		context.crafted.logger.info("Submitted value: '" + event.getTargetAs(Input.class).value.get() + "'");
	}
}
