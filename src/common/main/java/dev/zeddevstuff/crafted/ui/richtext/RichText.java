package dev.zeddevstuff.crafted.ui.richtext;

import dev.zeddevstuff.crafted.platform.IText;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class RichText implements IText
{
    public record Span(String text, RichTextStyle style)
    {
        public Span
        {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(style, "style");
            if(text.isEmpty())
                throw new IllegalArgumentException("Span text cannot be empty");
        }
    }

    private static final RichText EMPTY = new RichText(List.of());

    private final List<Span> spans;
    private final int length;

    private RichText(List<Span> spans)
    {
        this.spans = List.copyOf(spans);
        this.length = spans.stream().mapToInt(span -> span.text().length()).sum();
    }

    public static RichText empty() { return EMPTY; }
    public static RichText of(String text) { return of(text, RichTextStyle.DEFAULT); }

    public static RichText of(String text, RichTextStyle style)
    {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(style, "style");
        return text.isEmpty() ? EMPTY : new RichText(List.of(new Span(text, style)));
    }

    public static Builder builder() { return new Builder(); }

    public List<Span> spans() { return spans; }
    public int length() { return length; }
    public boolean isEmpty() { return spans.isEmpty(); }

    public String plainText()
    {
        var result = new StringBuilder(length);
        for(var span : spans)
            result.append(span.text());
        return result.toString();
    }

    @Override
    public String get() { return plainText(); }

    @Override
    public String format(Object... args)
    {
        try
        {
            return String.format(plainText(), args);
        }
        catch(Exception e)
        {
            return plainText();
        }
    }

    @Override
    public String getRawText() { return plainText(); }

    public RichText concat(RichText other)
    {
        Objects.requireNonNull(other, "other");
        if(isEmpty())
            return other;
        if(other.isEmpty())
            return this;
        return builder().append(this).append(other).build();
    }

    public RichText slice(int start, int end)
    {
        if(start < 0 || end < start || end > length)
            throw new IndexOutOfBoundsException("Invalid range [" + start + ", " + end + ") for text of length " + length);
        if(start == end)
            return EMPTY;
        if(start == 0 && end == length)
            return this;

        var builder = builder();
        int offset = 0;
        for(var span : spans)
        {
            int spanEnd = offset + span.text().length();
            int sliceStart = Math.max(start, offset);
            int sliceEnd = Math.min(end, spanEnd);
            if(sliceStart < sliceEnd)
                builder.append(span.text().substring(sliceStart - offset, sliceEnd - offset), span.style());
            offset = spanEnd;
            if(offset >= end)
                break;
        }
        return builder.build();
    }

    @Override
    public boolean equals(Object other)
    {
        return this == other || other instanceof RichText richText && spans.equals(richText.spans);
    }

    @Override
    public int hashCode() { return spans.hashCode(); }

    @Override
    public String toString() { return plainText(); }

    public static final class Builder
    {
        private final List<Span> spans = new ArrayList<>();
        private StringBuilder currentText = new StringBuilder();
        private RichTextStyle currentStyle;

        public Builder append(CharSequence text)
        {
            return append(text, RichTextStyle.DEFAULT);
        }

        public Builder append(CharSequence text, RichTextStyle style)
        {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(style, "style");
            if(text.length() == 0)
                return this;
            if(currentStyle != null && !currentStyle.equals(style))
                flush();
            currentStyle = style;
            currentText.append(text);
            return this;
        }

        public Builder append(RichText text)
        {
            Objects.requireNonNull(text, "text");
            for(var span : text.spans)
                append(span.text(), span.style());
            return this;
        }

        public RichText build()
        {
            flush();
            return spans.isEmpty() ? EMPTY : new RichText(spans);
        }

        private void flush()
        {
            if(currentText.length() == 0)
                return;
            spans.add(new Span(currentText.toString(), currentStyle));
            currentText = new StringBuilder();
            currentStyle = null;
        }
    }
}