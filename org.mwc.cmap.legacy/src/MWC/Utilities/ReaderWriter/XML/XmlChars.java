/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2026, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

package MWC.Utilities.ReaderWriter.XML;

import org.w3c.dom.Attr;
import org.w3c.dom.CharacterData;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

/**
 * Characters that XML 1.0 allows (#5112, #5012). Text pasted from other tools
 * can carry control characters: Word's line break is a vertical tab (U+000B).
 * Java's XML writer saves them as character references such as
 * <code>&amp;#11;</code>, which no XML 1.0 parser accepts, so the plot can't be
 * reopened. Debrief removes them when it saves, and when it reads an old file.
 *
 * Vertical tab and form feed (line and page breaks from word processors)
 * become line breaks; other control characters are dropped.
 */
public final class XmlChars {

	/**
	 * @param cp a Unicode code point
	 * @return whether XML 1.0 allows it in a document
	 */
	public static boolean isLegal(final int cp) {
		return cp == 0x9 || cp == 0xA || cp == 0xD || (cp >= 0x20 && cp <= 0xD7FF) || (cp >= 0xE000 && cp <= 0xFFFD)
				|| (cp >= 0x10000 && cp <= 0x10FFFF);
	}

	/**
	 * @param cp a code point that XML 1.0 forbids
	 * @return what to put in its place: a line break for a vertical tab or form
	 *         feed, otherwise nothing
	 */
	static String replacementFor(final int cp) {
		return cp == 0xB || cp == 0xC ? "\n" : "";
	}

	/**
	 * @param text some text, or null
	 * @return the text with every character XML 1.0 forbids replaced or removed
	 *         (the same object if there were none)
	 */
	public static String clean(final String text) {
		if (text == null) {
			return null;
		}
		int i = 0;
		while (i < text.length()) {
			final int cp = text.codePointAt(i);
			if (!isLegal(cp) || isLoneSurrogate(text, i)) {
				break;
			}
			i += Character.charCount(cp);
		}
		if (i == text.length()) {
			return text;
		}
		final StringBuilder sb = new StringBuilder(text.length());
		sb.append(text, 0, i);
		while (i < text.length()) {
			final int cp = text.codePointAt(i);
			if (isLoneSurrogate(text, i)) {
				// drop it
			} else if (isLegal(cp)) {
				sb.appendCodePoint(cp);
			} else {
				sb.append(replacementFor(cp));
			}
			i += Character.charCount(cp);
		}
		return sb.toString();
	}

	/**
	 * clean every text, comment and attribute value below this node, in place
	 *
	 * @param node the root, e.g. a document about to be saved
	 * @return how many values were changed
	 */
	public static int cleanTree(final Node node) {
		int changed = 0;
		if (node instanceof CharacterData) {
			final CharacterData data = (CharacterData) node;
			final String before = data.getData();
			final String after = clean(before);
			if (after != before) {
				data.setData(after);
				changed++;
			}
		}
		if (node instanceof Element) {
			final NamedNodeMap attrs = node.getAttributes();
			for (int a = 0; a < attrs.getLength(); a++) {
				final Attr attr = (Attr) attrs.item(a);
				final String before = attr.getValue();
				final String after = clean(before);
				if (after != before) {
					attr.setValue(after);
					changed++;
				}
			}
		}
		for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
			changed += cleanTree(child);
		}
		return changed;
	}

	/** a surrogate char without its partner (codePointAt returns it alone) */
	private static boolean isLoneSurrogate(final String text, final int i) {
		final char c = text.charAt(i);
		if (Character.isHighSurrogate(c)) {
			return i + 1 >= text.length() || !Character.isLowSurrogate(text.charAt(i + 1));
		}
		return Character.isLowSurrogate(c);
	}

	private XmlChars() {
	}
}
