package dev.zeddevstuff.crafted;

import dev.zeddevstuff.crafted.input.ImportantKeys;
import dev.zeddevstuff.crafted.input.KeyModifiers;
import dev.zeddevstuff.crafted.input.MouseButton;
import dev.zeddevstuff.crafted.input.events.KeyEvent;
import dev.zeddevstuff.crafted.mvvm.componentmodel.INotifyPropertyChanged;
import dev.zeddevstuff.crafted.mvvm.componentmodel.ObservableObject;
import dev.zeddevstuff.crafted.parsing.ParsedNode;
import dev.zeddevstuff.crafted.parsing.Parsers;
import dev.zeddevstuff.crafted.parsing.UIDocumentBuilder;
import dev.zeddevstuff.crafted.parsing.XmlParser;
import dev.zeddevstuff.crafted.platform.IText;
import dev.zeddevstuff.crafted.platform.MinecraftCanvas;
import dev.zeddevstuff.crafted.platform.TextConverter;
import dev.zeddevstuff.crafted.rendering.CraftedRenderer;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.Toast;
import dev.zeddevstuff.crafted.ui.ToastHandle;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.ui.elements.CraftedRoot;
import dev.zeddevstuff.crafted.utils.HotReloadable;
import dev.zeddevstuff.crafted.utils.Lazy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.appliedenergistics.yoga.style.StyleSizeLength;

import java.util.function.Predicate;
import java.util.function.Supplier;

public class CraftedScreen extends Screen
{
	protected final MinecraftCanvas canvas;
	protected final UIContext context;
	private HotReloadable<ParsedNode> hotReloadable;
	private final ParsedNode rootElementNode;
	private CraftedRoot rootElement;
    protected final INotifyPropertyChanged viewModel;
	private CraftedRenderer renderer;

	public CraftedScreen(CraftedRoot rootElement)
	{
		this(rootElement, new ObservableObject());
	}
	public CraftedScreen(CraftedRoot rootElement, INotifyPropertyChanged viewModel)
	{
		super(TextConverter.toMinecraftText(rootElement.title.get()));
		this.canvas = new MinecraftCanvas(Minecraft.getInstance());
		this.context = rootElement.ctx;
		this.viewModel = java.util.Objects.requireNonNull(viewModel);
		this.rootElementNode = null;
		this.rootElement = rootElement;
		rootElement.setDefaultBindingContext(viewModel);
		this.renderer = new CraftedRenderer(rootElement);
		context.inputHandler.setRootElement(rootElement);
		rootElement.refreshLayoutTree();
	}
	public CraftedScreen(UIContext ctx, ParsedNode rootElementNode)
	{
		this(ctx, rootElementNode, new ObservableObject());
	}
	public CraftedScreen(UIContext ctx, ParsedNode rootElementNode, INotifyPropertyChanged viewModel)
	{
		super(TextConverter.toMinecraftText(Parsers.parseText(rootElementNode.attributes().getOrDefault("title", null), IText.literal("Crafted Screen"))));
		this.canvas = new MinecraftCanvas(Minecraft.getInstance());
		this.context = ctx;
		this.viewModel = java.util.Objects.requireNonNull(viewModel);
		this.rootElementNode = rootElementNode;
	}
	public CraftedScreen(UIContext ctx, String xml)
	{
		this(ctx, XmlParser.parse(xml));
	}
	public CraftedScreen(UIContext ctx, String xml, INotifyPropertyChanged viewModel)
	{
		this(ctx, XmlParser.parse(xml), viewModel);
	}
	public CraftedScreen(UIContext ctx, HotReloadable<ParsedNode> hotReloadable)
	{
		this(ctx, hotReloadable, new ObservableObject());
	}
	public CraftedScreen(UIContext ctx, HotReloadable<ParsedNode> hotReloadable, INotifyPropertyChanged viewModel)
	{
		this(ctx, hotReloadable.getValue(), viewModel);
		this.hotReloadable = hotReloadable;
		hotReloadable.addListener((newValue) -> {
			try
			{
				context.clearTemplates();
				var newRoot = UIDocumentBuilder.buildTreeWithDefaultContext(ctx, newValue, this.viewModel);
				this.rootElement = newRoot.as(CraftedRoot.class);
				this.renderer = new CraftedRenderer(rootElement);
				context.inputHandler.setRootElement(rootElement);
				rootElement.refreshLayoutTree();
			}
			catch(Exception e)
			{
				ctx.crafted.logger.error("Failed to hot reload '" + hotReloadable.file + "'", e);
			}
		});
	}

	@Override
	protected void init()
	{
		context.clearTemplates();
		initContext(context);
        var rootElement = (CraftedRoot) UIDocumentBuilder.buildTreeWithDefaultContext(context, rootElementNode, viewModel);
		this.rootElement = rootElement;
		this.renderer = new CraftedRenderer(rootElement);
		context.inputHandler.setRootElement(rootElement);
		treeBuilt(rootElement);
		rootElement.refreshLayoutTree();
	}

	/**
	 * Override this method to initialize the {@link UIContext} before the tree is built. <br>
	 * This is useful for registering callbacks and other context-related things.
	 * @param ctx
	 */
	public void initContext(UIContext ctx) {}
	/**
	 * Override this method to do something after the tree is built. <br>
	 * This is mostly used for finding and storing references to elements for later use.
	 * @param rootElement
	 */
	public void treeBuilt(CraftedRoot rootElement) {}

	public ToastHandle showToast(Toast toast)
	{
		return rootElement.showToast(toast);
	}

	public CraftedElement getElementById(String id)
	{
		return rootElement == null ? null : rootElement.getElementById(id);
	}
	public <T extends CraftedElement> T getElementById(String id, Class<T> type)
	{
		var element = getElementById(id);
		return element == null ? null : element.as(type);
	}
	public Supplier<CraftedElement> template(String id)
	{
		return context.template(id, rootElement == null ? null : rootElement.getDefaultBindingContext());
	}
	public <T extends CraftedElement> Supplier<T> template(Class<T> type, String id)
	{
		return context.template(type, id, rootElement == null ? null : rootElement.getDefaultBindingContext());
	}
	public CraftedElement findElement(Predicate<CraftedElement> predicate)
	{
		return rootElement == null ? null : rootElement.findDescendant(predicate);
	}
	public <T extends CraftedElement> T findElement(Predicate<CraftedElement> predicate, Class<T> type)
	{
		var element = findElement(predicate);
		return element == null ? null : element.as(type);
	}
	public <T extends CraftedElement> T findElement(Class<T> type)
	{
		return findElement(type::isInstance, type);
	}
	public CraftedElement[] findElements(Predicate<CraftedElement> predicate)
	{
		return rootElement == null ? new CraftedElement[0] : rootElement.findElements(predicate);
	}

	//Timer timer = new Timer();
	@Override
	public void render(GuiGraphics guiGraphics, int i, int i1, float v)
	{
//      timer.start();
		super.render(guiGraphics, i, i1, v);
		canvas.setGraphics(guiGraphics);
		float deltaTime = canvas.deltaTime();
		rootElement.updateToasts(deltaTime);
		rootElement.updateTooltip(deltaTime);
		rootElement.layoutTree(width, height);
		rootElement.positionTooltip(width, height);
		rootElement.positionToasts(width, height);
		rootElement.layoutTree(width, height);
		renderer.render(canvas);
//		timer.stop();
//		guiGraphics.drawString(minecraft.font, "render took " + timer.getElapsedTimeMillis() + " ms", 10, 10, 0xFFFFFFFF);
	}

	protected Lazy<CraftedElement> el(String id)
	{
		return new Lazy<>(() -> rootElement.getElementById(id));
	}
	protected <T extends CraftedElement> Lazy<T> el(String id, Class<T> type)
	{
		return new Lazy<>(() -> {
			var el = rootElement.getElementById(id);
			if(el != null)
				return el.as(type);
			return null;
		});
	}
	protected Lazy<CraftedElement> el(Predicate<CraftedElement> predicate)
	{
		return new Lazy<>(() -> rootElement.findDescendant(predicate));
	}
	protected <T extends CraftedElement> Lazy<T> el(Predicate<CraftedElement> predicate, Class<T> type)
	{
		return new Lazy<>(() -> {
			var el = rootElement.findDescendant(predicate);
			if(el != null)
				return el.as(type);
			return null;
		});
	}

	protected <T> T handle(Class<T> type, String name, T callback)
	{
		context.registerHandler(type, name, callback);
		return callback;
	}

	// I'm never finding a use for this
	@Override
	protected void rebuildWidgets() {}

	@Override
	public void resize(Minecraft minecraft, int width, int height)
	{
		super.resize(minecraft, width, height);
		rootElement.width.set(StyleSizeLength.points(width));
		rootElement.height.set(StyleSizeLength.points(height));
		rootElement.refreshLayoutTree();
		rootElement.layoutTree(width, height);
	}

	// region Input Handling

	@Override
	public void mouseMoved(double mouseX, double mouseY)
	{
		super.mouseMoved(mouseX, mouseY);
		context.inputHandler.handleMouseMoved((float)mouseX, (float)mouseY);
	}
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
	{
		context.inputHandler.handleMouseScrolled((float)mouseX, (float)mouseY, (float)scrollX, (float)scrollY);
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		context.inputHandler.handleMousePressed((float)mouseX, (float)mouseY, MouseButton.fromCode(button));
		return super.mouseClicked(mouseX, mouseY, button);
	}
	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button)
	{
		context.inputHandler.handleMouseReleased((float)mouseX, (float)mouseY, MouseButton.fromCode(button));
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean charTyped(char c, int modifiers)
	{
		context.inputHandler.handleCharTyped(c, KeyModifiers.fromFlags(modifiers));
		return super.charTyped(c, modifiers);
	}
	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers)
	{
		if(keyCode == ImportantKeys.ESCAPE)
		{
			if(context.inputHandler.getFocusedElement() != null)
				context.inputHandler.setFocus(null, KeyEvent.press(context.inputHandler.getFocusedElement(), keyCode, scanCode, (char) 0, KeyModifiers.fromFlags(modifiers)));
			else
				onClose();
		}
		context.inputHandler.handleKeyPressed(keyCode, scanCode, KeyModifiers.fromFlags(modifiers));
		return super.keyPressed(keyCode, scanCode, modifiers);
	}


	@Override
	public boolean keyReleased(int keyCode, int scanCode, int modifiers)
	{
		context.inputHandler.handleKeyReleased(keyCode, scanCode, KeyModifiers.fromFlags(modifiers));
		return super.keyReleased(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean shouldCloseOnEsc() { return false; }

	// endregion Input Handling
	@Override
	public void onClose()
	{
		hotReloadable.close();
		super.onClose();
	}
}
