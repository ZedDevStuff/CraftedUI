package dev.zeddevstuff.crafted.platform;

import dev.zeddevstuff.crafted.types.Float2;
import dev.zeddevstuff.crafted.ui.richtext.RichText;

/**
 * A
 */
public interface IFont
{
	String getName();
	Float2 measureText(String text, float fontSize, float wrapWidth);
	default Float2 measureText(IText text, float fontSize, float wrapWidth)
	{
		if(text instanceof RichText richText)
			return measureText(richText, fontSize, wrapWidth);
		return measureText(text.get(), fontSize, wrapWidth);
	}
	default Float2 measureText(RichText text, float fontSize, float wrapWidth)
	{
		return measureText(text.plainText(), fontSize, wrapWidth);
	}
}
