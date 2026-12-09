package dev.zeddevstuff.crafted.parsing;

import dev.zeddevstuff.crafted.platform.IText;
import dev.zeddevstuff.crafted.types.*;
import dev.zeddevstuff.crafted.ui.richtext.RichText;
import dev.zeddevstuff.crafted.ui.richtext.RichTextStyle;
import org.appliedenergistics.yoga.*;
import org.appliedenergistics.yoga.style.StyleLength;
import org.appliedenergistics.yoga.style.StyleSizeLength;

import java.util.ArrayDeque;
import java.util.Locale;

public class Parsers
{
	public static String parseString(String value, String defaultValue)
	{
		if (value == null)
			return defaultValue;
		return value;
	}
	public static IText parseText(String value, IText defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			if(value.startsWith("loc:"))
				return IText.localized(value.substring(4));
			var richText = parseRichText(value, null);
			if(richText != null && !richText.equals(RichText.of(value)))
				return richText;
			return IText.literal(value);
		}
		catch (Exception e)
		{
			return defaultValue;
		}
	}
	private record RichTextTag(String name, String value, boolean closing) {}
	private record RichTextStyleFrame(String name, RichTextStyle previousStyle) {}

	public static RichText parseRichText(String value, RichText defaultValue)
	{
		if(value == null)
			return defaultValue;
		try
		{
			var builder = RichText.builder();
			var styles = new ArrayDeque<RichTextStyleFrame>();
			var style = RichTextStyle.DEFAULT;
			int textStart = 0;
			int cursor = 0;
			while(cursor < value.length())
			{
				int angleOpen = value.indexOf('<', cursor);
				int bracketOpen = value.indexOf('[', cursor);
				if(angleOpen < 0 && bracketOpen < 0)
					break;
				boolean angleTag = bracketOpen < 0 || angleOpen >= 0 && angleOpen < bracketOpen;
				int open = angleTag ? angleOpen : bracketOpen;
				char closingDelimiter = angleTag ? '>' : ']';
				int close = value.indexOf(closingDelimiter, open + 1);
				if(close < 0)
				{
					cursor = open + 1;
					continue;
				}
				var tag = parseRichTextTag(value.substring(open + 1, close));
				if(tag == null)
				{
					cursor = open + 1;
					continue;
				}

				builder.append(value.substring(textStart, open), style);
				if(tag.closing())
				{
					if(!styles.isEmpty() && styles.peek().name().equals(tag.name()))
						style = styles.pop().previousStyle();
					else
						builder.append(value.substring(open, close + 1), style);
				}
				else
				{
					var nextStyle = applyRichTextTag(tag, style);
					if(nextStyle == null)
						builder.append(value.substring(open, close + 1), style);
					else
					{
						styles.push(new RichTextStyleFrame(tag.name(), style));
						style = nextStyle;
					}
				}
				cursor = close + 1;
				textStart = cursor;
			}
			builder.append(value.substring(textStart), style);
			return builder.build();
		}
		catch(Exception e)
		{
			return defaultValue;
		}
	}

	private static RichTextTag parseRichTextTag(String source)
	{
		String raw = source.trim();
		boolean closing = raw.startsWith("/");
		if(closing)
			raw = raw.substring(1).trim();
		int separator = raw.indexOf('=');
		String name = (separator < 0 ? raw : raw.substring(0, separator)).trim().toLowerCase(Locale.ROOT);
		String value = separator < 0 ? null : raw.substring(separator + 1).trim();
		if(value != null && value.length() >= 2)
		{
			char first = value.charAt(0);
			char last = value.charAt(value.length() - 1);
			if((first == '\'' && last == '\'') || (first == '"' && last == '"'))
				value = value.substring(1, value.length() - 1).trim();
		}
		boolean takesValue = name.equals("color") || name.equals("background") || name.equals("font");
		if(name.isEmpty() || (closing ? value != null : takesValue != (value != null)))
			return null;
		if(!takesValue && !name.equals("b") && !name.equals("bold") && !name.equals("i") && !name.equals("italic")
			&& !name.equals("u") && !name.equals("underline") && !name.equals("s") && !name.equals("strike")
			&& !name.equals("strikethrough") && !name.equals("code"))
			return null;
		if(!closing && takesValue && (value == null || value.isEmpty()))
			return null;
		return new RichTextTag(name, value, closing);
	}

	private static RichTextStyle applyRichTextTag(RichTextTag tag, RichTextStyle style)
	{
		return switch(tag.name())
		{
			case "b", "bold" -> style.withBold(true);
			case "i", "italic" -> style.withItalic(true);
			case "u", "underline" -> style.withUnderlined(true);
			case "s", "strike", "strikethrough" -> style.withStrikethrough(true);
			case "color" -> {
				Color color = Color.tryParse(tag.value(), null);
				yield color == null ? null : style.withForeground(color);
			}
			case "background" -> {
				Color color = Color.tryParse(tag.value(), null);
				yield color == null ? null : style.withBackground(color);
			}
			case "font" -> style.withFontFamily(tag.value());
			case "code" -> style.withFontFamily("minecraft:uniform").withBackground(new Color(32, 32, 32));
			default -> null;
		};
	}
	public static Integer parseInt(String value, Integer defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return Integer.parseInt(value);
		}
		catch (NumberFormatException e)
		{
			return defaultValue;
		}
	}
	public static Float parseFloat(String value, Float defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return Float.parseFloat(value.replace(",", "."));
		}
		catch (NumberFormatException e)
		{
			return defaultValue;
		}
	}
	public static Boolean parseBoolean(String value, Boolean defaultValue)
	{
		if (value == null)
			return defaultValue;
		if(value.equalsIgnoreCase("true"))
            return true;
        else if(value.equalsIgnoreCase("false"))
            return false;
        else
            return defaultValue;
	}
	public static Boolean parseBooleanIndeterminate(String value, Boolean defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			if(value.equalsIgnoreCase("true"))
				return true;
			else if(value.equalsIgnoreCase("false"))
				return false;
			else
				return null;
		}
		catch (Exception e)
		{
			return defaultValue;
		}
	}
	public static StyleLength parseStyleLength(String value, StyleLength defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			if (value.endsWith("px"))
				return StyleLength.points(Integer.parseInt(value.substring(0, value.length() - 2)));
			else if (value.endsWith("%"))
				return StyleLength.percent(Integer.parseInt(value.substring(0, value.length() - 1)));
			else if (value.equals("auto"))
				return StyleLength.ofAuto();
			else
				return StyleLength.points(Integer.parseInt(value));
		}
		catch (NumberFormatException e)
		{
			return defaultValue;
		}
	}
	public static StyleLength2 parseStyleLength2(String value, StyleLength2 defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			String[] parts = value.split("[, ]+");
			if (parts.length == 1)
			{
				StyleLength length = parseStyleLength(parts[0], StyleLength.ofAuto());
				return new StyleLength2(length, length);
			}
			else if (parts.length == 2)
			{
				return new StyleLength2(parseStyleLength(parts[0], StyleLength.ofAuto()), parseStyleLength(parts[1], StyleLength.ofAuto()));
			}
			else
			{
				return defaultValue;
			}
		}
		catch (Exception e)
		{
			return defaultValue;
		}
	}
	public static StyleLength4 parseStyleLength4(String value, StyleLength4 defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			String[] parts = value.split("[, ]+");
			if (parts.length == 1)
			{
				StyleLength length = parseStyleLength(parts[0], StyleLength.ofAuto());
				return new StyleLength4(length, length, length, length);
			}
			else if (parts.length == 2)
			{
				StyleLength vertical = parseStyleLength(parts[0], StyleLength.ofAuto());
				StyleLength horizontal = parseStyleLength(parts[1], StyleLength.ofAuto());
				return new StyleLength4(vertical, horizontal, vertical, horizontal);
			}
			else if (parts.length == 4)
			{
				return new StyleLength4(
						parseStyleLength(parts[0], StyleLength.ofAuto()),
						parseStyleLength(parts[1], StyleLength.ofAuto()),
						parseStyleLength(parts[2], StyleLength.ofAuto()),
						parseStyleLength(parts[3], StyleLength.ofAuto())
				);
			}
			else
			{
				return defaultValue;
			}
		}
		catch (Exception e)
		{
			return defaultValue;
		}
	}
	public static StyleSizeLength parseStyleSizeLength(String value, StyleSizeLength defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			if (value.endsWith("px"))
				return StyleSizeLength.points(Integer.parseInt(value.substring(0, value.length() - 2)));
			else if (value.endsWith("%"))
				return StyleSizeLength.percent(Integer.parseInt(value.substring(0, value.length() - 1)));
			else if (value.equals("auto"))
				return StyleSizeLength.ofAuto();
			else if (value.equals("stretch"))
				return StyleSizeLength.ofStretch();
			else if (value.equals("fit-content"))
				return StyleSizeLength.ofFitContent();
			else if (value.equals("max-content"))
				return StyleSizeLength.ofMaxContent();
			else
				return StyleSizeLength.points(Integer.parseInt(value));
		}
		catch (NumberFormatException e)
		{
			return defaultValue;
		}
	}
	public static StyleSizeLength2 parseStyleSizeLength2(String value, StyleSizeLength2 defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			String[] parts = value.split("[, ]+");
			if (parts.length == 1)
			{
				StyleSizeLength length = parseStyleSizeLength(parts[0], StyleSizeLength.ofAuto());
				return new StyleSizeLength2(length, length);
			}
			else if (parts.length == 2)
			{
				return new StyleSizeLength2(parseStyleSizeLength(parts[0], StyleSizeLength.ofAuto()), parseStyleSizeLength(parts[1], StyleSizeLength.ofAuto()));
			}
			else
			{
				return defaultValue;
			}
		}
		catch (Exception e)
		{
			return defaultValue;
		}
	}
	public static YogaDirection parseYogaDirection(String value, YogaDirection defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaDirection.valueOf(value.toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaFlexDirection parseYogaFlexDirection(String value, YogaFlexDirection defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaFlexDirection.valueOf(value.replace("-", "_").toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaPhysicalEdge parseYogaPhysicalEdge(String s, YogaPhysicalEdge yogaPhysicalEdge)
	{
		if(s == null)
			return yogaPhysicalEdge;
		try
		{
			return YogaPhysicalEdge.valueOf(s.toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return yogaPhysicalEdge;
		}
	}
	public static YogaJustify parseYogaJustify(String value, YogaJustify defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaJustify.valueOf(value.replace("-", "_").toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaAlign parseYogaAlign(String value, YogaAlign defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaAlign.valueOf(value.replace("-", "_").toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaPositionType parseYogaPositionType(String value, YogaPositionType defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaPositionType.valueOf(value.toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static TooltipPosition parseTooltipPosition(String value, TooltipPosition defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return TooltipPosition.valueOf(value.toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static PopoverPlacement parsePopoverPlacement(String value, PopoverPlacement defaultValue)
	{
		if(value == null)
			return defaultValue;
		try
		{
			return PopoverPlacement.valueOf(value.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT));
		}
		catch(IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaWrap parseYogaWrap(String value, YogaWrap defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaWrap.valueOf(value.replace("-", "_").toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaOverflow parseYogaOverflow(String value, YogaOverflow defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaOverflow.valueOf(value.toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaDisplay parseYogaDisplay(String value, YogaDisplay defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaDisplay.valueOf(value.toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static YogaBoxSizing parseYogaBoxSizing(String value, YogaBoxSizing defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return YogaBoxSizing.valueOf(value.replace("-", "_").toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException e)
		{
			return defaultValue;
		}
	}
	public static Color parseColor(String value, Color defaultValue)
	{
		if (value == null)
			return defaultValue;
		try
		{
			return Color.tryParse(value, defaultValue);
		}
		catch (Exception e)
		{
			return defaultValue;
		}
	}
}
