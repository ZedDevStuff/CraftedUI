package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.Prop;
import dev.zeddevstuff.crafted.ProxyProp;
import dev.zeddevstuff.crafted.annotations.DefineElement;
import dev.zeddevstuff.crafted.input.ImportantKeys;
import dev.zeddevstuff.crafted.input.MouseButton;
import dev.zeddevstuff.crafted.input.events.*;
import dev.zeddevstuff.crafted.mvvm.componentmodel.ObservableCollection;
import dev.zeddevstuff.crafted.platform.ICanvas;
import dev.zeddevstuff.crafted.rendering.IRenders;
import dev.zeddevstuff.crafted.rendering.IRendersType;
import dev.zeddevstuff.crafted.types.Color;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.utils.ColorUtils;
import org.appliedenergistics.yoga.YogaDimension;
import org.appliedenergistics.yoga.YogaPositionType;
import org.appliedenergistics.yoga.style.StyleLength;
import org.appliedenergistics.yoga.style.StyleSizeLength;
import org.appliedenergistics.yoga.style.YogaStyle;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@DefineElement("Dropdown")
public class Dropdown extends CraftedElement
{
	private static final int OPTION_HEIGHT = 20;

	public final Prop<ObservableCollection<?>> options = registerProp(ObservableCollection.class, "options", null, this::parseList);
	public final Prop<IStringProvider> labelProvider = registerProp(IStringProvider.class, "labelProvider", Object::toString, this::parseFunction);
	public final Prop<ISubmitEventHandler> onSubmit = registerProp(ISubmitEventHandler.class, "onSubmit", null, this::parseSubmitEventHandler);
	public final Prop<Object> selectedValue = new Prop<>(Object.class, "selectedValue", null, (a,b) -> null);
	public final ProxyProp<Class<?>> valueType = new ProxyProp<>(Class.class, "valueType", s -> {},  () -> options.get() != null ? options.get().getElementType() : null);
	private IRendersType<Object> customOptionRenderer = null;

	private final ScrollView popup;

	private boolean isOpen = false;
	private boolean hasKeyboardPreview = false;
	private Object keyboardPreviewValue;

	public Dropdown(UIContext ctx, Map<String, String> attributes)
	{
		super(ctx, attributes);
		popup = new ScrollView(ctx, Map.of());
		popup.horizontalScrollbar.set(false);
		popup.color.set(Color.Black);
		popup.positionType.set(YogaPositionType.ABSOLUTE);
		popup.zIndex.set(1000);
		options.addListener(this::optionsUpdated);
		renderer.addListener((a,b, newValue) -> rendererChangeHandler(newValue));
		rendererChangeHandler(renderer.get());
	}

	private ObservableCollection<?> parseList(String s, ObservableCollection<?> list)
	{
		var value = getBindingContext().getProperty(s).get();
		return value instanceof ObservableCollection<?> collection ? collection : null;
	}

	private IStringProvider parseFunction(String s, IStringProvider function)
	{
		var value = getBindingContext().getProperty(s).get();
		if(value instanceof IStringProvider stringProvider)
			return stringProvider;
		return Object::toString;
	}
	private ISubmitEventHandler parseSubmitEventHandler(String s, ISubmitEventHandler defaultValue)
	{
		return ctx.getHandler(ISubmitEventHandler.class, s);
	}

	private void rendererChangeHandler(IRenders newValue)
	{
		// This relies on my naming convention. Respect it or this will break. You're also free to make your own Dropdown.
		String rendererName = newValue.getClass().getSimpleName().toLowerCase(Locale.ROOT).replace("renderer", "");
		updatePopupRenderers(rendererName);
	}
	private void updatePopupRenderers(String renderer)
	{
		popup.setRenderer(renderer);
		for(var child : popup.getChildren())
			if(child instanceof DropdownOption option)
				option.setRenderer(renderer);
	}

	public void setSelected(Object value)
	{
		var optionsList = options.get();
		if(optionsList == null || !optionsList.contains(value))
			return;
		selectedValue.set(value);
		if(isOpen)
		{
			closePopup();
			ctx.inputHandler.setFocus(this, null);
		}
	}
	private void optionsUpdated(Prop<ObservableCollection<?>> prop, ObservableCollection<?> oldValue, ObservableCollection<?> newValue)
	{
		if(isOpen)
			closePopup();
		popup.removeChildren(popup.getChildren().toArray(new CraftedElement[0]));
		if(newValue == null || newValue.isEmpty())
		{
			selectedValue.set(null);
			popup.scrollY.set(0);
			return;
		}
		for(var option : newValue)
		{
			var optionElement = new DropdownOption(option);
			popup.addChild(optionElement);
		}
		if(!newValue.contains(selectedValue.get()))
			selectedValue.set(newValue.getFirst());
		scrollToSelectedOption();
	}

	public void togglePopup()
	{
		if(isOpen)
			closePopup();
		else
		{
			isOpen = true;
			hasKeyboardPreview = false;
			keyboardPreviewValue = null;
			setPopupLayout();
			popup.scrollX.set(0);
			addChild(popup);
			scrollToSelectedOption();
		}
	}
	private void closePopup()
	{
		if(!isOpen)
			return;
		isOpen = false;
		hasKeyboardPreview = false;
		keyboardPreviewValue = null;
		removeChild(popup);
	}
	private void scrollToSelectedOption()
	{
		var optionsList = options.get();
		if(optionsList == null)
			return;
		Object targetValue = hasKeyboardPreview ? keyboardPreviewValue : selectedValue.get();
		int selectedIndex = optionsList.indexOf(targetValue);
		popup.scrollY.set(Math.max(0, selectedIndex) * OPTION_HEIGHT);
	}
	private void moveSelection(int offset)
	{
		var optionsList = options.get();
		if(optionsList == null || optionsList.isEmpty())
			return;
		Object currentValue = hasKeyboardPreview ? keyboardPreviewValue : selectedValue.get();
		int selectedIndex = optionsList.indexOf(currentValue);
		if(selectedIndex < 0)
			selectedIndex = offset > 0 ? 0 : optionsList.size() - 1;
		else
			selectedIndex = Math.clamp(selectedIndex + offset, 0, optionsList.size() - 1);
		keyboardPreviewValue = optionsList.get(selectedIndex);
		hasKeyboardPreview = true;
		scrollToSelectedOption();
	}
	private void commitKeyboardSelection()
	{
		if(hasKeyboardPreview)
			selectedValue.set(keyboardPreviewValue);
	}
	private void closePopupIfFocusLeaves(FocusEvent event)
	{
		if(isOpen && event.newFocus != this && !isAncestorOf(event.newFocus))
			closePopup();
	}
	private void submit(UIEvent source)
	{
		var handler = onSubmit.get();
		if(handler != null)
			handler.onEvent(new SubmitEvent(this, source));
	}
	private void setPopupLayout()
	{
		var layout = getLayout();
		popup.left.set(StyleLength.points(layout.x));
		popup.top.set(StyleLength.points(layout.y + layout.height));
		popup.width.set(StyleSizeLength.points(layout.width));
		popup.height.set(StyleSizeLength.points(50));
	}

	@Override
	public boolean receivesInputEvents() { return true; }
	@Override
	public boolean isFocusable() { return true; }
	@Override
	public boolean isTooltipEnabled() { return !isOpen && super.isTooltipEnabled(); }

	@Override
	public void handleFocusLost(FocusEvent event)
	{
		closePopupIfFocusLeaves(event);
	}

	@Override
	public void onKeyPress(KeyEvent event)
	{
		if(event.keyCode == ImportantKeys.UP || event.keyCode == ImportantKeys.DOWN)
		{
			if(options.get() == null || options.get().isEmpty())
				return;
			if(!isOpen)
				togglePopup();
			moveSelection(event.keyCode == ImportantKeys.DOWN ? 1 : -1);
			event.consume();
			return;
		}
		if(isOpen && event.keyCode == ImportantKeys.ESCAPE)
		{
			closePopup();
			ctx.inputHandler.setFocus(this, event);
			event.consume();
		}
		else if(isOpen && (event.keyCode == ImportantKeys.ENTER || event.keyCode == ImportantKeys.SPACE))
		{
			commitKeyboardSelection();
			submit(event);
			closePopup();
			ctx.inputHandler.setFocus(this, event);
			event.consume();
		}
	}

	@Override
	public void onClick(ClickEvent event)
	{
		if(event.source == ClickEvent.Source.KEYBOARD || event.button == MouseButton.LEFT)
			togglePopup();
		event.consume();
	}

	public static void register(dev.zeddevstuff.crafted.Crafted crafted)
	{
		crafted.elements.registerElement(Dropdown.class, "Dropdown", Dropdown::new);
		crafted.renderers.registerRenderer(Dropdown.class, "default", new DefaultRenderer());
		crafted.renderers.registerRenderer(Dropdown.class, "crafted", new CraftedRenderer());
		crafted.renderers.registerRenderer(DropdownOption.class, "default", new DropdownOption.DefaultRenderer());
		crafted.renderers.registerRenderer(DropdownOption.class, "crafted", new DropdownOption.CraftedRenderer());
	}

	public static class DefaultRenderer implements IRendersType<Dropdown>
	{
		@Override
		public Class<?> getElementType() { return Dropdown.class; }
		@Override
		public void render(ICanvas canvas, Dropdown element)
		{
			element.setPopupLayout();
			if(element.selectedValue.isNull())
				return;
			var layout = element.getLayout();
			var label = element.labelProvider.get().getString(element.selectedValue.get());
			var textSize = element.ctx.crafted.defaultTextSettings.font().measureText(label, 1, 0);
			int centeredX = (int) (layout.x + (layout.width - textSize.width()) / 2);
			int centeredY = (int) (layout.y + (layout.height - textSize.height()) / 2);
			var theme = element.ctx.theme;
			Color borderColor = element.state.isDisabled()
				? theme.disabled()
				: (element.state.isFocused() || element.state.isHovered())
					? Color.White
					: Color.Gray;
			canvas.drawRect(layout.x, layout.y, layout.width, layout.height, borderColor);
			canvas.drawRect(layout.x + 1, layout.y + 1, layout.width - 2, layout.height - 2, Color.Black);
			canvas.drawText(label, centeredX, centeredY, element.ctx.crafted.defaultTextSettings, Color.White);
		}
	}
	public static class CraftedRenderer implements IRendersType<Dropdown>
		// TODO: Give more flair to this, looks too bland IMO
	{
		@Override
		public Class<?> getElementType() { return Dropdown.class; }
		@Override
			public void render(ICanvas canvas, Dropdown element)
		{
			element.setPopupLayout();
			if(element.selectedValue.isNull())
				return;
			var layout = element.getLayout();
			var label = element.labelProvider.get().getString(element.selectedValue.get());
			var textSize = element.ctx.crafted.defaultTextSettings.font().measureText(label, 1, 0);
			int centeredX = (int) (layout.x + (layout.width - textSize.width()) / 2);
			int centeredY = (int) (layout.y + (layout.height - textSize.height()) / 2);
			var theme = element.ctx.theme;
			Color backgroundColor = theme.getColorByNameOrDefault(element.style.get(), theme.primary());
			Color borderColor = element.state.isDisabled()
				? theme.disabled()
				: (element.state.isFocused() || element.state.isHovered())
					? ColorUtils.bestContrast(theme.getColorByNameOrDefault("on"+element.style.get(), theme.onPrimary()), Color.White, Color.Black)
					: theme.getColorByNameOrDefault("on"+element.style.get(), theme.onPrimary());
			Color textColor = element.ctx.theme.getColorByNameOrDefault("on"+element.style.get(), theme.onPrimary());
			canvas.drawRect(layout.x, layout.y, layout.width, layout.height, borderColor);
			canvas.drawRect(layout.x + 1, layout.y + 1, layout.width - 2, layout.height - 2, backgroundColor);
			canvas.drawText(label, centeredX, centeredY, element.ctx.crafted.defaultTextSettings, textColor);
		}
	}

	public interface IStringProvider
	{
		String getString(Object obj);
	}

	private class DropdownOption extends CraftedElement
	{
		public final Object value;
		public DropdownOption(Object value)
		{
			super(Dropdown.this.ctx, Map.of());
			this.value = value;
			String renderer = Dropdown.this.renderer.get().getClass().getSimpleName().toLowerCase(Locale.ROOT).replace("renderer", "");
			setRenderer(renderer);
		}

		public boolean isSelected()
		{
			Object highlightedValue = Dropdown.this.hasKeyboardPreview
				? Dropdown.this.keyboardPreviewValue
				: Dropdown.this.selectedValue.get();
			return Objects.equals(value, highlightedValue);
		}

		@Override
		protected YogaStyle initLayoutNode(YogaStyle style, Map<String, String> attributes)
		{
			style.setDimension(YogaDimension.HEIGHT, StyleSizeLength.points(20));
			return style;
		}

		public IRendersType<Object> customRenderer()
		{
			return customOptionRenderer;
		}
		public IStringProvider labelProvider()
		{
			return labelProvider.get();
		}

		public void onClick(ClickEvent event)
		{
			if(event.button == null || event.button == MouseButton.LEFT)
			{
				setSelected(value);
				submit(event);
			}
			event.consume();
		}
		@Override
		public void onFocusLost(FocusEvent event)
		{
			closePopupIfFocusLeaves(event);
		}
        @Override
		public boolean receivesInputEvents() { return true; }
		@Override
		public boolean isFocusable() { return true; }

		private static class DefaultRenderer implements IRendersType<DropdownOption>
		{
			@Override
			public Class<?> getElementType() { return DropdownOption.class; }
			@Override
			public void render(ICanvas canvas, DropdownOption element)
			{
				var label = element.labelProvider().getString(element.value);
				var textSize = element.ctx.crafted.defaultFont.measureText(label, 1, 0);
				var layout = element.getLayout();
				int centeredX = (int) (layout.x + (layout.width - textSize.width()) / 2);
				int centeredY = (int) (layout.y + (layout.height - textSize.height()) / 2);
				canvas.drawRect(layout.x, layout.y, layout.width, layout.height, element.state.isHoveredOrFocused() || element.isSelected() ? Color.Gray : Color.Black);
				canvas.drawText(label, centeredX, centeredY, element.ctx.crafted.defaultTextSettings, Color.White);
			}
		}

		private static class CraftedRenderer implements IRendersType<DropdownOption>
		{
			@Override
			public Class<?> getElementType() { return DropdownOption.class; }
			@Override
			public void render(ICanvas canvas, DropdownOption element)
			{
				var layout = element.getLayout();
				var textSize = element.ctx.crafted.defaultFont.measureText(element.labelProvider().getString(element.value), 1, 0);
				int centeredX = (int) (layout.x + (layout.width - textSize.width()) / 2);
				int centeredY = (int) (layout.y + (layout.height - textSize.height()) / 2);
				Color backgroundColor, textColor;
				switch (element.style.get())
				{
					case "secondary" -> {
						backgroundColor = element.state.isHoveredOrFocused() || element.isSelected() ? element.ctx.theme.secondary() : ColorUtils.adjustLightness(element.ctx.theme.secondary(), -0.15f);
						textColor = element.ctx.theme.onSecondary();
					}
					case "error" -> {
						backgroundColor = element.state.isHoveredOrFocused() || element.isSelected() ? element.ctx.theme.error() : ColorUtils.adjustLightness(element.ctx.theme.error(), -0.15f);
						textColor = element.ctx.theme.onError();
					}
					case "warning" -> {
						backgroundColor = element.state.isHoveredOrFocused() || element.isSelected() ? element.ctx.theme.warning() : ColorUtils.adjustLightness(element.ctx.theme.warning(), -0.15f);
						textColor = element.ctx.theme.onWarning();
					}
					case "success" -> {
						backgroundColor = element.state.isHoveredOrFocused() || element.isSelected() ? element.ctx.theme.success() : ColorUtils.adjustLightness(element.ctx.theme.success(), -0.15f);
						textColor = element.ctx.theme.onSuccess();
					}
					case "info" -> {
						backgroundColor = element.state.isHoveredOrFocused() || element.isSelected() ? element.ctx.theme.info() : ColorUtils.adjustLightness(element.ctx.theme.info(), -0.15f);
						textColor = element.ctx.theme.onInfo();
					}
					default -> {
						backgroundColor = element.state.isHoveredOrFocused() || element.isSelected() ? element.ctx.theme.primary() : ColorUtils.adjustLightness(element.ctx.theme.primary(), -0.15f);
						textColor = element.ctx.theme.onPrimary();
					}
				}
				canvas.drawRect(layout.x, layout.y, layout.width, layout.height, backgroundColor);
				canvas.drawText(element.labelProvider().getString(element.value), centeredX, centeredY, element.ctx.crafted.defaultTextSettings, textColor);
			}
		}
	}
}
