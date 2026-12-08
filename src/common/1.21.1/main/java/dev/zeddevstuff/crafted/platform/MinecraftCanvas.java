package dev.zeddevstuff.crafted.platform;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.zeddevstuff.crafted.types.Color;
import dev.zeddevstuff.crafted.types.Rect;
import dev.zeddevstuff.crafted.types.TextSettings;
import dev.zeddevstuff.crafted.ui.richtext.RichText;
import dev.zeddevstuff.crafted.ui.richtext.RichTextStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.text.BreakIterator;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

public class MinecraftCanvas implements ICanvas
{
	private final Minecraft minecraft;
	private GuiGraphics graphics;
	private final Deque<Float> opacityStack = new ArrayDeque<>();
	private float opacity = 1.0f;
	public void setGraphics(GuiGraphics graphics)
	{
		this.graphics = graphics;
		updateTint();
	}

	public MinecraftCanvas(Minecraft minecraft)
	{
		this.minecraft = minecraft;
	}

	@Override
	public void beginOpacity(float opacity)
	{
		opacityStack.push(this.opacity);
		this.opacity *= normalizeOpacity(opacity);
		updateTint();
	}

	@Override
	public void endOpacity()
	{
		if(opacityStack.isEmpty())
			throw new IllegalStateException("No opacity scope to end");
		opacity = opacityStack.pop();
		updateTint();
	}

	private static float normalizeOpacity(float opacity)
	{
		return Float.isNaN(opacity) ? 0.0f : Math.clamp(opacity, 0.0f, 1.0f);
	}

	private void updateTint()
	{
		if(graphics != null)
			graphics.setColor(1.0f, 1.0f, 1.0f, opacity);
	}

	@Override
	public void drawRect(int x, int y, int width, int height, Color color)
	{
		enableBlend();
		graphics.fill(x, y, x + width, y + height, color.withOpacity(opacity).toArgbInt());
	}

	@Override
	public void drawText(String text, int x, int y, TextSettings settings, Color color)
	{
		enableBlend();
		if(settings.font() == null)
			return;
		if(settings.font() instanceof MinecraftFont font)
		{
			if(settings.shouldWrap())
			{
				if(settings.shadow())
					graphics.drawWordWrap(font.font, Component.literal(text),
						x + settings.shadowDirection().x, y + settings.shadowDirection().y,
						(int) settings.wrapWidth(), settings.shadowColor().withOpacity(opacity).toArgbInt());
				graphics.drawWordWrap(font.font, Component.literal(text), x, y, (int) settings.wrapWidth(), color.withOpacity(opacity).toArgbInt());
			}
			else
			{
				if(settings.shadow())
					graphics.drawString(font.font, Component.literal(text),
						x + settings.shadowDirection().x, y + settings.shadowDirection().y,
						settings.shadowColor().withOpacity(opacity).toArgbInt(), false);
				graphics.drawString(font.font, text, x, y, color.withOpacity(opacity).toArgbInt(), false);
			}
		}
		else
			throw new IllegalArgumentException("Unsupported font type: " + settings.font().getClass().getName());
	}

	@Override
	public void drawText(IText text, int x, int y, TextSettings settings, Color color)
	{
		enableBlend();
		if(text instanceof RichText richText)
		{
			drawText(richText, x, y, settings, color);
			return;
		}
		if(settings.font() == null)
			return;
		if(settings.font() instanceof MinecraftFont font)
		{

			if(settings.shouldWrap())
			{
				if(settings.shadow())
					graphics.drawWordWrap(font.font, Component.literal(text.get()),
						x + settings.shadowDirection().x, y + settings.shadowDirection().y,
						(int) settings.wrapWidth(), settings.shadowColor().withOpacity(opacity).toArgbInt());
				graphics.drawWordWrap(font.font, Component.literal(text.get()), x, y, (int) settings.wrapWidth(), color.withOpacity(opacity).toArgbInt());
			}
			else
			{
				if(settings.shadow())
					graphics.drawString(font.font, Component.literal(text.get()),
						x + settings.shadowDirection().x, y + settings.shadowDirection().y,
						settings.shadowColor().withOpacity(opacity).toArgbInt(), false);
				graphics.drawString(font.font, Component.literal(text.get()), x, y, color.withOpacity(opacity).toArgbInt(), false);
			}
		}
		else
			throw new IllegalArgumentException("Unsupported font type: " + settings.font().getClass().getName());
	}

	@Override
	public void drawText(RichText text, int x, int y, TextSettings settings, Color color)
	{
		enableBlend();
		if(settings.font() == null || text.isEmpty())
			return;
		if(!(settings.font() instanceof MinecraftFont font))
			throw new IllegalArgumentException("Unsupported font type: " + settings.font().getClass().getName());

		int[] cursor = { x, y };
		for(var span : text.spans())
		{
			String value = span.text();
			int start = 0;
			while(start < value.length())
			{
				int newline = value.indexOf('\n', start);
				int end = newline < 0 ? value.length() : newline;
				drawRichTextLine(value.substring(start, end), span.style(), cursor, x, settings, color, font);
				if(newline < 0)
					break;
				cursor[0] = x;
				cursor[1] += font.font.lineHeight;
				start = newline + 1;
			}
		}
	}

	private void drawRichTextLine(String text, RichTextStyle style, int[] cursor, int lineStartX,
								  TextSettings settings, Color color, MinecraftFont font)
	{
		if(text.isEmpty())
			return;
		var breaker = BreakIterator.getLineInstance(Locale.ROOT);
		breaker.setText(text);
		int start = breaker.first();
		for(int end = breaker.next(); end != BreakIterator.DONE; start = end, end = breaker.next())
		{
			String part = text.substring(start, end);
			Component component = font.styledText(part, style, null);
			int width = font.font.width(component);
			if(settings.shouldWrap() && cursor[0] > lineStartX
				&& cursor[0] + width > lineStartX + settings.wrapWidth())
			{
				cursor[0] = lineStartX;
				cursor[1] += font.font.lineHeight;
			}
			if(settings.shouldWrap() && cursor[0] == lineStartX && width > settings.wrapWidth())
			{
				for(int offset = 0; offset < part.length();)
				{
					int codePoint = part.codePointAt(offset);
					String character = new String(Character.toChars(codePoint));
					Component characterComponent = font.styledText(character, style, null);
					int characterWidth = font.font.width(characterComponent);
					if(cursor[0] > lineStartX && cursor[0] + characterWidth > lineStartX + settings.wrapWidth())
					{
						cursor[0] = lineStartX;
						cursor[1] += font.font.lineHeight;
					}
					drawRichTextPart(characterComponent, character, style, cursor, characterWidth, settings, color, font);
					offset += Character.charCount(codePoint);
				}
			}
			else
				drawRichTextPart(component, part, style, cursor, width, settings, color, font);
		}
	}

	private void drawRichTextPart(Component component, String value, RichTextStyle style, int[] cursor,
								  int width, TextSettings settings, Color color, MinecraftFont font)
	{
		if(style.background() != null)
			graphics.fill(cursor[0], cursor[1], cursor[0] + width, cursor[1] + font.font.lineHeight, style.background().withOpacity(opacity).toArgbInt());
		if(settings.shadow())
			graphics.drawString(font.font, font.styledText(value, style, settings.shadowColor()),
				cursor[0] + settings.shadowDirection().x, cursor[1] + settings.shadowDirection().y,
				settings.shadowColor().withOpacity(opacity).toArgbInt(), false);
		graphics.drawString(font.font, component, cursor[0], cursor[1], color.withOpacity(opacity).toArgbInt(), false);
		cursor[0] += width;
	}

	@Override
	public void drawTexture(ITexture texture, Rect dest)
	{
		enableBlend();
		if(texture instanceof MinecraftTexture mcTex)
		{
			if(mcTex.getKind() == ITexture.Kind.SIMPLE && mcTex.getResourceLocation() != null)
				graphics.blit(mcTex.getResourceLocation(),
					(int) dest.minX(), (int) dest.minY(),
					0f, 0f,
					(int) dest.width(), (int) dest.height(),
					(int) dest.width(), (int) dest.height());
			else if(mcTex.getKind() == ITexture.Kind.SPRITE && mcTex.getResourceLocation() != null)
				graphics.blitSprite(mcTex.getResourceLocation(),
					(int) dest.minX(), (int) dest.minY(),
					(int) dest.width(), (int) dest.height());
		}
	}

	@Override
	public void drawTexture(ITexture texture, Rect src, Rect dest)
	{
		enableBlend();
		if(texture instanceof MinecraftTexture mcTex)
		{
			if(mcTex.getKind() == ITexture.Kind.SIMPLE && mcTex.getResourceLocation() != null)
				// I don't even remember how this one works, I'll probably only touch it if someone complains about it, I'm not using it in my own stuff yet either.
				graphics.blit(mcTex.getResourceLocation(),
					(int) dest.minX(), (int) dest.minY(),
					src.uOffset(texture.getWidth()), src.vOffset(texture.getHeight()),
					(int) dest.width(), (int) dest.height(),
					(int) (dest.width() * src.uScale(16)),
					(int) (dest.height() * src.vScale(16)));
			else if(mcTex.getKind() == ITexture.Kind.SPRITE && mcTex.getResourceLocation() != null)
				graphics.blitSprite(mcTex.getResourceLocation(),
					(int) src.width(), (int) src.height(),
					(int) src.minX(), (int) src.minY(),
					(int) dest.minX(), (int) dest.minY(),
					(int) dest.width(), (int) dest.height());
		}
	}

	@Override
	public void beginTransform()
	{
		graphics.pose().pushPose();
	}
	@Override
	public void translate(float x, float y)
	{
		graphics.pose().translate(x, y, 0);
	}
	@Override
	public void rotate(float angle)
	{
		graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
	}
	@Override
	public void scale(float x, float y)
	{
		graphics.pose().scale(x, y, 1);
	}
	@Override
	public void endTransform()
	{
		graphics.pose().popPose();
	}

	@Override
	public void beginClip(int x, int y, int width, int height)
	{
		graphics.enableScissor(x, y, x + width, y + height);
	}
	@Override
	public boolean clipContains(int x, int y)
	{
		return graphics.containsPointInScissor(x, y);
	}
	@Override
	public void endClip()
	{
		graphics.disableScissor();
	}

	@Override
	public void enableBlend()
	{
		RenderSystem.enableBlend();
	}

	@Override
	public void disableBlend()
	{
		RenderSystem.disableBlend();
	}

	@Override
	public float deltaTime()
	{
		return minecraft.getTimer().getRealtimeDeltaTicks() / 20f;
	}
}
