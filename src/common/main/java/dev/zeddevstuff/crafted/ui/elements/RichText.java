package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.Prop;
import dev.zeddevstuff.crafted.ProxyProp;
import dev.zeddevstuff.crafted.annotations.DefineElement;
import dev.zeddevstuff.crafted.annotations.Description;
import dev.zeddevstuff.crafted.parsing.Parsers;
import dev.zeddevstuff.crafted.platform.ICanvas;
import dev.zeddevstuff.crafted.platform.IFont;
import dev.zeddevstuff.crafted.rendering.IRendersType;
import dev.zeddevstuff.crafted.types.Color;
import dev.zeddevstuff.crafted.types.TextSettings;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.ui.richtext.RichTextStyle;
import org.appliedenergistics.yoga.YogaFlexDirection;
import org.appliedenergistics.yoga.YogaNodeType;
import org.appliedenergistics.yoga.style.StyleSizeLength;

import java.util.Map;

@DefineElement("RichText")
@Description("Displays rich text with formatting tags.")
public class RichText extends CraftedElement
{
	static void register(Crafted crafted)
	{
		crafted.elements.registerElement(RichText.class, "RichText", RichText::new);
		crafted.renderers.registerRenderer(RichText.class, "default", new Renderer());
	}

	public final Prop<dev.zeddevstuff.crafted.ui.richtext.RichText> text = registerProp(
		dev.zeddevstuff.crafted.ui.richtext.RichText.class, "text",
		dev.zeddevstuff.crafted.ui.richtext.RichText.of("Rich text"), Parsers::parseRichText);
	public final Prop<TextSettings> settings = new Prop<>(TextSettings.class, "settings", TextSettings.DEFAULT);
	public final ProxyProp<IFont> font;
	public final ProxyProp<Float> fontScale = registerProp(Float.class, "fontScale", settings.get()::size,
		value -> settings.set(settings.get().withSize(value)), Parsers::parseFloat);
	public final ProxyProp<Float> wrapWidth = registerProp(Float.class, "wrapWidth", settings.get()::wrapWidth,
		value -> settings.set(settings.get().withWrapWidth(value)), Parsers::parseFloat);
	public final Prop<Boolean> textWrap = registerProp(Boolean.class, "textWrap", true, Parsers::parseBoolean);
	public final ProxyProp<Boolean> shadow = registerProp(Boolean.class, "shadow", settings.get()::shadow,
		value -> settings.set(settings.get().withShadow(value)), Parsers::parseBoolean);
	public final ProxyProp<Color> shadowColor = registerProp(Color.class, "shadowColor", settings.get()::shadowColor,
		value -> settings.set(settings.get().withShadowColor(value)), Parsers::parseColor);
	public final Prop<Color> color = registerProp("color", Color.White, this::parseColor);

	public RichText(UIContext ctx, Map<String, String> attributes)
	{
		super(ctx, attributes);
		settings.set(ctx.crafted.defaultTextSettings);
		font = registerProp(IFont.class, "font", settings.get()::font,
			value -> settings.set(settings.get().withFont(value)), ctx.crafted::getFontOrDefault);
		node.setNodeType(YogaNodeType.TEXT);
		text.addListener((prop, oldValue, newValue) -> refreshLayout());
		settings.addListener((prop, oldValue, newValue) -> refreshLayout());
		textWrap.addListener((prop, oldValue, newValue) -> refreshLayout());
	}

	@Override
	protected void refreshLayout()
	{
		var currentFont = font.get();
		if(currentFont == null)
			return;
		var size = currentFont.measureText(text.get(), settings.get().size(), settings.get().wrapWidth());
		var layoutWidth = textWrap.get() && settings.get().shouldWrap() ? settings.get().wrapWidth() : size.width();
		width.set(StyleSizeLength.points(layoutWidth));
		height.set(StyleSizeLength.points(size.height()));
	}

	@Override
	protected boolean updateLayoutAfterLayout()
	{
		if(!textWrap.get())
			return false;
		var currentFont = font.get();
		if(currentFont == null)
			return false;
		var naturalWidth = currentFont.measureText(text.get(), settings.get().size(), -1).width();
		if(naturalWidth <= 0)
			return false;
		var parent = getParent();
		float parentWidth = parent == null ? naturalWidth : parent.getLayout().width;
		if(parent != null && (parent.flexDirection.get() == YogaFlexDirection.ROW
			|| parent.flexDirection.get() == YogaFlexDirection.ROW_REVERSE))
		{
			var siblingWidth = 0f;
			for(var sibling : parent.getChildren())
				if(sibling != this)
					siblingWidth += sibling.getLayout().width;
			var gap = parent.columnGap.get().resolve(parentWidth).unwrapOrDefault(0);
			parentWidth = Math.max(0f, parentWidth - siblingWidth - gap * Math.max(0, parent.getChildren().size() - 1));
		}
		var nextWrapWidth = parentWidth > 0 ? Math.min(naturalWidth, parentWidth) : naturalWidth;
		if(settings.get().wrapWidth() == nextWrapWidth)
			return false;
		settings.set(settings.get().withWrapWidth(nextWrapWidth + 1));
		return true;
	}

	public static class Renderer implements IRendersType<RichText>
	{
		@Override
		public Class<?> getElementType() { return RichText.class; }

		@Override
		public void render(ICanvas canvas, RichText element)
		{
			float scale = element.settings.get().size();
			var drawSettings = element.settings.get().shouldWrap()
				? element.settings.get().withWrapWidth(element.settings.get().wrapWidth() / scale)
				: element.settings.get();
			canvas.beginTransform();
			canvas.scale(scale, scale);
			canvas.drawText(element.text.get(), (int)(element.getLayout().x / scale),
				(int)(element.getLayout().y / scale), drawSettings, element.color.get());
			canvas.endTransform();
		}
	}
}