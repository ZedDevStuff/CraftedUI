package dev.zeddevstuff.crafted.ui.richtext;

import dev.zeddevstuff.crafted.types.Color;

public record RichTextStyle(
    Color foreground,
    Color background,
    String fontFamily,
    boolean bold,
    boolean italic,
    boolean underlined,
    boolean strikethrough
)
{
    public static final RichTextStyle DEFAULT = new RichTextStyle(null, null, null, false, false, false, false);

    public RichTextStyle withForeground(Color foreground) { return new RichTextStyle(foreground, background, fontFamily, bold, italic, underlined, strikethrough); }
    public RichTextStyle withBackground(Color background) { return new RichTextStyle(foreground, background, fontFamily, bold, italic, underlined, strikethrough); }
    public RichTextStyle withFontFamily(String fontFamily) { return new RichTextStyle(foreground, background, fontFamily, bold, italic, underlined, strikethrough); }
    public RichTextStyle withBold(boolean bold) { return new RichTextStyle(foreground, background, fontFamily, bold, italic, underlined, strikethrough); }
    public RichTextStyle withItalic(boolean italic) { return new RichTextStyle(foreground, background, fontFamily, bold, italic, underlined, strikethrough); }
    public RichTextStyle withUnderlined(boolean underlined) { return new RichTextStyle(foreground, background, fontFamily, bold, italic, underlined, strikethrough); }
    public RichTextStyle withStrikethrough(boolean strikethrough) { return new RichTextStyle(foreground, background, fontFamily, bold, italic, underlined, strikethrough); }
}