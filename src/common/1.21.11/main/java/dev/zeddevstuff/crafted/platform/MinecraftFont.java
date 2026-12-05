package dev.zeddevstuff.crafted.platform;

import dev.zeddevstuff.crafted.types.Color;
import dev.zeddevstuff.crafted.types.Float2;
import dev.zeddevstuff.crafted.ui.richtext.RichText;
import dev.zeddevstuff.crafted.ui.richtext.RichTextStyle;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;

public class MinecraftFont implements IFont
{
	private final String name;
	public final Font font;

	public MinecraftFont(String name, Font font)
	{
		this.name = name;
		this.font = font;
	}

	@Override
	public String getName() { return name; }

	@Override
	public Float2 measureText(String text, float fontScale, float wrapWidth)
	{
		if(wrapWidth <= 0)
		{
			return new Float2(Math.max(0, font.width(text) - 1) * fontScale, font.lineHeight * fontScale);
		}
		else
		{
			var lines = font.getSplitter().splitLines(text, (int)wrapWidth, Style.EMPTY);
			var maxWidth = 0;
			for(var line : lines)
				maxWidth = Math.max(maxWidth, Math.max(0, font.width(line) - 1));
			return new Float2(maxWidth * fontScale, font.wordWrapHeight(FormattedText.of(text), (int)wrapWidth));
		}
	}

	@Override
	public Float2 measureText(RichText text, float fontScale, float wrapWidth)
	{
		if(text.isEmpty())
			return new Float2(0, 0);

		var component = Component.empty();
		for(var span : text.spans())
			component.append(styledText(span.text(), span.style(), null));

		if(wrapWidth <= 0)
			return new Float2(Math.max(0, font.width(component) - 1) * fontScale, font.lineHeight * fontScale);

		var nativeWrapWidth = wrapWidth / fontScale;
		var lines = font.getSplitter().splitLines(component, (int)nativeWrapWidth, Style.EMPTY);
		var maxWidth = 0;
		for(var line : lines)
			maxWidth = Math.max(maxWidth, Math.max(0, font.width(line) - 1));
		return new Float2(maxWidth * fontScale, lines.size() * font.lineHeight * fontScale);
	}

	public Component styledText(String text, RichTextStyle style, Color foregroundOverride)
	{
		Style minecraftStyle = Style.EMPTY;
		Color foreground = foregroundOverride != null ? foregroundOverride : style.foreground();
		if(foreground != null)
			minecraftStyle = minecraftStyle.withColor(TextColor.fromRgb(foreground.toArgbInt() & 0xFFFFFF));
		minecraftStyle = minecraftStyle.withBold(style.bold())
			.withItalic(style.italic())
			.withUnderlined(style.underlined())
			.withStrikethrough(style.strikethrough());
		if(style.fontFamily() != null)
			minecraftStyle = minecraftStyle.withFont(new FontDescription.Resource(Identifier.parse(style.fontFamily())));
		return Component.literal(text).setStyle(minecraftStyle);
	}
}
