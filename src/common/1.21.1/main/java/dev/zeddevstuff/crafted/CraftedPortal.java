package dev.zeddevstuff.crafted;

import dev.zeddevstuff.crafted.input.ImportantKeys;
import dev.zeddevstuff.crafted.input.KeyModifiers;
import dev.zeddevstuff.crafted.input.MouseButton;
import dev.zeddevstuff.crafted.input.events.KeyEvent;
import dev.zeddevstuff.crafted.parsing.ParsedNode;
import dev.zeddevstuff.crafted.parsing.UIDocumentBuilder;
import dev.zeddevstuff.crafted.parsing.XmlParser;
import dev.zeddevstuff.crafted.platform.MinecraftCanvas;
import dev.zeddevstuff.crafted.platform.TextConverter;
import dev.zeddevstuff.crafted.rendering.CraftedRenderer;
import dev.zeddevstuff.crafted.types.Rect;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.Toast;
import dev.zeddevstuff.crafted.ui.ToastHandle;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.ui.elements.CraftedRoot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import org.appliedenergistics.yoga.style.StyleSizeLength;
import org.checkerframework.checker.nullness.qual.NonNull;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;


/**
 * A widget that renders a Crafted UI tree.
 */
public class CraftedPortal extends AbstractWidget
{
	protected final MinecraftCanvas canvas;
	protected final UIContext context;
	protected final CraftedRoot rootElement;
	protected final CraftedRenderer renderer;
	public CraftedPortal(Rect rect, CraftedRoot rootElement)
	{
		super((int)rect.minX(), (int)rect.minY(), (int)rect.width(), (int)rect.height(), TextConverter.toMinecraftText(rootElement.title.get()));
		this.canvas = new MinecraftCanvas(Minecraft.getInstance());
		this.context = rootElement.ctx;
		this.rootElement = rootElement;
		this.renderer = new CraftedRenderer(rootElement);
		context.inputHandler.setRootElement(rootElement);
		rootElement.width.set(StyleSizeLength.points(rect.width()));
		rootElement.height.set(StyleSizeLength.points(rect.height()));
		rootElement.refreshLayoutTree();
	}
	public CraftedPortal(Rect rect, UIContext ctx, Function<UIContext, CraftedRoot> rootElementFactory)
	{
		this(rect, rootElementFactory.apply(ctx));
	}
	public CraftedPortal(Rect rect, UIContext ctx, ParsedNode rootElementNode)
	{
		this(rect, ctx, (context) -> {
			context.clearTemplates();
			return (CraftedRoot) UIDocumentBuilder.buildTree(context, rootElementNode);
		});
	}
	public CraftedPortal(Rect rect, UIContext ctx, String xml)
	{
		this(rect, ctx, XmlParser.parse(xml));
	}

	public CraftedElement getElementById(String id)
	{
		return rootElement.getElementById(id);
	}
	public <T extends CraftedElement> T getElementById(String id, Class<T> type)
	{
		var element = getElementById(id);
		return element == null ? null : element.as(type);
	}
	public Supplier<CraftedElement> template(String id)
	{
		return context.template(id, rootElement.getDefaultBindingContext());
	}
	public <T extends CraftedElement> Supplier<T> template(Class<T> type, String id)
	{
		return context.template(type, id, rootElement.getDefaultBindingContext());
	}

	public ToastHandle showToast(Toast toast)
	{
		return rootElement.showToast(toast);
	}
	public CraftedElement findElement(Predicate<CraftedElement> predicate)
	{
		return rootElement.findDescendant(predicate);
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
		return rootElement.findElements(predicate);
	}

	@Override
	protected void renderWidget(@Nonnull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick)
	{
		canvas.setGraphics(guiGraphics);
		float deltaTime = canvas.deltaTime();
		rootElement.updateToasts(deltaTime);
		rootElement.updateTooltip(deltaTime);
		rootElement.layoutTree(width, height);
		rootElement.positionTooltip(width, height);
		rootElement.positionToasts(width, height);
		rootElement.layoutTree(width, height);
		canvas.beginTransform();
		canvas.translate(getX(), getY());
		renderer.render(canvas);
		canvas.endTransform();
	}


	public void handleMouseMoved(double mouseX, double mouseY)
	{
		if(rootElement.contains((float) mouseX - getX(), (float) mouseY - getY()))
			context.inputHandler.handleMouseMoved((float) mouseX - getX(), (float) mouseY - getY());
		else
			context.inputHandler.handleMouseMoved(Float.MAX_VALUE, Float.MAX_VALUE);
	}

	public boolean handleMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
	{
		if(rootElement.contains((float) mouseX - getX(), (float) mouseY - getY()))
			context.inputHandler.handleMouseScrolled((float)mouseX, (float)mouseY, (float)scrollX, (float)scrollY);
		return false;
	}

	public void handleMouseClicked(double mouseX, double mouseY, int button)
	{
		if(rootElement.contains((float) mouseX - getX(), (float) mouseY - getY()))
			context.inputHandler.handleMousePressed((float) mouseX - getX(), (float) mouseY - getY(), MouseButton.fromCode(button));
		else
			context.inputHandler.handleMousePressed(Float.MAX_VALUE, Float.MAX_VALUE, MouseButton.fromCode(button));
	}

	public boolean handleMouseReleased(double mouseX, double mouseY, int button)
	{
		if(rootElement.contains((float) mouseX - getX(), (float) mouseY - getY()))
			context.inputHandler.handleMouseReleased((float) mouseX - getX(), (float) mouseY - getY(), MouseButton.fromCode(button));
		else
			context.inputHandler.handleMouseReleased(Float.MAX_VALUE, Float.MAX_VALUE, MouseButton.fromCode(button));
		return false;
	}


	public void handleCharTyped(char c, int modifiers)
	{
		if(isFocused())
			context.inputHandler.handleCharTyped(c, KeyModifiers.fromFlags(modifiers));
	}

	public void handleKeyPressed(int keyCode, int scanCode, int modifiers)
	{
		// Not sure how to handle this
		if(!isFocused())
			return;
		if(keyCode == ImportantKeys.ESCAPE)
		{
			if(context.inputHandler.getFocusedElement() != null)
				context.inputHandler.setFocus(null, KeyEvent.press(context.inputHandler.getFocusedElement(), keyCode, scanCode, (char) 0, KeyModifiers.fromFlags(modifiers)));
		}
		if(!wasJustFocused)
			context.inputHandler.handleKeyPressed(keyCode, scanCode, KeyModifiers.fromFlags(modifiers));
		wasJustFocused = false;
	}


	public void handleKeyReleased(int keyCode, int scanCode, int modifiers)
	{
		context.inputHandler.handleKeyReleased(keyCode, scanCode, KeyModifiers.fromFlags(modifiers));
	}

	private boolean wasJustFocused = false;
	@Override
	public @Nullable ComponentPath nextFocusPath(@Nonnull FocusNavigationEvent focusNavigationEvent)
	{
		ComponentPath path = super.nextFocusPath(focusNavigationEvent);
		if(focusNavigationEvent instanceof FocusNavigationEvent.TabNavigation tabNav)
			if(tabNav.forward())
			{
				if(!isFocused())
				{
					wasJustFocused = true;
					context.inputHandler.focusFirstElement();
				}
				if(!context.inputHandler.isFocusedElementLast())
					path = ComponentPath.path(this);
				else if(isFocused())
					context.inputHandler.setFocus(null, KeyEvent.press(null, ImportantKeys.TAB, 0, (char) 0, KeyModifiers.fromFlags(0)));
			}
			else
			{
				if(!isFocused())
				{
					wasJustFocused = true;
					context.inputHandler.focusLastElement();
				}
				if(context.inputHandler.isFocusedElementLast() && !context.inputHandler.isFocusedElementFirst())
					path = ComponentPath.path(this);
				else if(isFocused())
					context.inputHandler.setFocus(null, KeyEvent.press(null, ImportantKeys.TAB, 0, (char) 0, KeyModifiers.fromFlags(0)));
			}
		else if(focusNavigationEvent instanceof FocusNavigationEvent.ArrowNavigation arrowNav)
		{
			// TODO: Handle arrow navigation
		}
		return path;
	}

	@Override
	protected void updateWidgetNarration(@NonNull NarrationElementOutput narrationElementOutput)
	{
	}
}
