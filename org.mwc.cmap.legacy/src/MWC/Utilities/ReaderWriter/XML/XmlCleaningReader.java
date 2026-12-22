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

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a Debrief plot file so that the XML parser can cope with the damage
 * seen in analysts' files (#5112, #5012):
 * <ul>
 * <li>characters XML 1.0 forbids, written raw or as references such as
 * <code>&amp;#11;</code>, are replaced or dropped as {@link XmlChars} does when
 * saving;</li>
 * <li>a bare <code>&amp;</code> that starts no entity is read as a literal
 * ampersand;</li>
 * <li>in a UTF-8 file (Debrief always writes UTF-8), bytes that aren't valid
 * UTF-8, typically from an editor that saved the file as Windows-1252, are read
 * as Windows-1252 characters.</li>
 * </ul>
 * A well-formed file reads exactly as before. {@link #getRepairs()} counts what
 * was changed, so the analyst can be told.
 */
public class XmlCleaningReader extends Reader {

	private static final Pattern ENCODING = Pattern.compile("^\\s*<\\?xml[^>]*encoding\\s*=\\s*[\"']([^\"']+)[\"']");

	private static final Charset CP1252 = Charset.forName("windows-1252");

	/** longest entity or character reference we look for */
	private static final int MAX_REF = 12;

	private final InputStream _bytes;

	/** used instead of our own UTF-8 decoding, for files in another encoding */
	private final Reader _otherEncoding;

	/** chars decoded but not yet handed on */
	private final StringBuilder _pending = new StringBuilder();
	private int _pendingPos = 0;

	/** lookahead used while checking a reference */
	private final StringBuilder _ahead = new StringBuilder();

	/** inside a CDATA section or comment, where a bare &amp; is legal */
	private String _literalUntil = null;

	/** the last few chars of a CDATA section or comment, to spot its end */
	private final StringBuilder _tail = new StringBuilder();

	private int _repairs = 0;

	private boolean _eof = false;

	public XmlCleaningReader(final InputStream in) throws IOException {
		final BufferedInputStream buf = new BufferedInputStream(in, 8192);
		buf.mark(512);
		final byte[] head = buf.readNBytes(256);
		buf.reset();
		int skip = 0;
		if (head.length >= 3 && (head[0] & 0xFF) == 0xEF && (head[1] & 0xFF) == 0xBB && (head[2] & 0xFF) == 0xBF) {
			skip = 3;
		}
		final Matcher m = ENCODING.matcher(new String(head, skip, head.length - skip, StandardCharsets.ISO_8859_1));
		Charset declared = StandardCharsets.UTF_8;
		if (m.find()) {
			try {
				declared = Charset.forName(m.group(1).trim());
			} catch (final IllegalArgumentException e) {
				// unknown name: let UTF-8 (with Windows-1252 fallback) have a go
			}
		}
		buf.skipNBytes(skip);
		if (StandardCharsets.UTF_8.equals(declared)) {
			_bytes = buf;
			_otherEncoding = null;
		} else {
			_bytes = null;
			_otherEncoding = new InputStreamReader(buf, declared);
		}
	}

	@Override
	public void close() throws IOException {
		if (_otherEncoding != null) {
			_otherEncoding.close();
		} else {
			_bytes.close();
		}
	}

	/**
	 * @return how many characters were dropped, replaced or re-read so far
	 */
	public int getRepairs() {
		return _repairs;
	}

	@Override
	public int read(final char[] cbuf, final int off, final int len) throws IOException {
		if (len == 0) {
			return 0;
		}
		int n = 0;
		while (n < len) {
			if (_pendingPos >= _pending.length()) {
				_pending.setLength(0);
				_pendingPos = 0;
				if (!fill()) {
					break;
				}
				continue;
			}
			final int count = Math.min(len - n, _pending.length() - _pendingPos);
			_pending.getChars(_pendingPos, _pendingPos + count, cbuf, off + n);
			_pendingPos += count;
			n += count;
		}
		return n == 0 ? -1 : n;
	}

	/** decode and clean the next piece into _pending; false at the end */
	private boolean fill() throws IOException {
		final int c = nextChar();
		if (c < 0) {
			return false;
		}
		if (_literalUntil != null) {
			emit(c);
			_tail.appendCodePoint(c);
			if (_tail.length() > _literalUntil.length()) {
				_tail.delete(0, _tail.length() - _literalUntil.length());
			}
			if (_tail.toString().equals(_literalUntil)) {
				_literalUntil = null;
				_tail.setLength(0);
			}
			return true;
		}
		if (c == '<') {
			_pending.append('<');
			// CDATA or comment? Look at what follows, without cleaning it yet
			final String start = peek(8);
			if (start.startsWith("![CDATA[")) {
				_literalUntil = "]]>";
			} else if (start.startsWith("!--")) {
				_literalUntil = "-->";
			}
			return true;
		}
		if (c == '&') {
			readReference();
			return true;
		}
		emit(c);
		return true;
	}

	/** add a decoded char, cleaning it */
	private void emit(final int cp) {
		if (XmlChars.isLegal(cp)) {
			_pending.appendCodePoint(cp);
		} else {
			_pending.append(replacement(cp));
			_repairs++;
		}
	}

	/**
	 * the text that replaces an illegal char. A line break is written as a
	 * reference outside CDATA and comments, since a parser turns a literal one in
	 * an attribute value into a space.
	 */
	private String replacement(final int cp) {
		final String res = XmlChars.replacementFor(cp);
		return _literalUntil == null && "\n".equals(res) ? "&#10;" : res;
	}

	/** we've just read '&': copy a valid reference, otherwise repair it */
	private void readReference() throws IOException {
		final StringBuilder ref = new StringBuilder();
		int c;
		while (ref.length() < MAX_REF && (c = nextChar()) >= 0) {
			ref.appendCodePoint(c);
			if (c == ';' || !(Character.isLetterOrDigit(c) || c == '#' || c == '_' || c == ':' || c == '-' || c == '.')) {
				break;
			}
		}
		final String body = ref.toString();
		final int semi = body.indexOf(';');
		if (semi > 0) {
			final String name = body.substring(0, semi);
			final Integer cp = charRef(name);
			if (cp != null) {
				if (XmlChars.isLegal(cp)) {
					_pending.append('&').append(body, 0, semi + 1);
				} else {
					_pending.append(replacement(cp));
					_repairs++;
				}
				pushBack(body.substring(semi + 1));
				return;
			}
			if (name.matches("[A-Za-z_:][A-Za-z0-9._:-]*")) {
				_pending.append('&').append(body, 0, semi + 1);
				pushBack(body.substring(semi + 1));
				return;
			}
		}
		// a bare ampersand
		_pending.append("&amp;");
		_repairs++;
		pushBack(body);
	}

	/** @return the code point of "#123" or "#x7B", or null if it isn't one */
	private static Integer charRef(final String name) {
		try {
			if (name.startsWith("#x") || name.startsWith("#X")) {
				return Integer.parseInt(name.substring(2), 16);
			}
			if (name.startsWith("#")) {
				return Integer.parseInt(name.substring(1));
			}
		} catch (final NumberFormatException e) {
			// not a number: not a character reference
		}
		return null;
	}

	private void pushBack(final String text) {
		_ahead.insert(0, text);
	}

	/** look at the next chars without consuming them */
	private String peek(final int count) throws IOException {
		final StringBuilder got = new StringBuilder();
		int c;
		while (got.length() < count && (c = nextChar()) >= 0) {
			got.appendCodePoint(c);
		}
		pushBack(got.toString());
		return got.toString();
	}

	/** the next code point, from the lookahead or the file; -1 at the end */
	private int nextChar() throws IOException {
		if (_ahead.length() > 0) {
			final int cp = _ahead.codePointAt(0);
			_ahead.delete(0, Character.charCount(cp));
			return cp;
		}
		if (_eof) {
			return -1;
		}
		final int cp = _otherEncoding != null ? readOther() : readUtf8();
		if (cp < 0) {
			_eof = true;
		}
		return cp;
	}

	private int readOther() throws IOException {
		final int c = _otherEncoding.read();
		if (c < 0 || !Character.isHighSurrogate((char) c)) {
			return c;
		}
		final int low = _otherEncoding.read();
		if (low >= 0 && Character.isLowSurrogate((char) low)) {
			return Character.toCodePoint((char) c, (char) low);
		}
		if (low >= 0) {
			pushBack(String.valueOf((char) low));
		}
		// a lone surrogate: not legal XML
		return 0xFFFF;
	}

	/** decode one UTF-8 character, reading a stray byte as Windows-1252 */
	private int readUtf8() throws IOException {
		final int b0 = _bytes.read();
		if (b0 < 0x80) {
			return b0;
		}
		final int extra;
		int cp;
		if (b0 >= 0xC2 && b0 <= 0xDF) {
			extra = 1;
			cp = b0 & 0x1F;
		} else if (b0 >= 0xE0 && b0 <= 0xEF) {
			extra = 2;
			cp = b0 & 0x0F;
		} else if (b0 >= 0xF0 && b0 <= 0xF4) {
			extra = 3;
			cp = b0 & 0x07;
		} else {
			return fromCp1252(b0);
		}
		_bytes.mark(extra);
		for (int i = 0; i < extra; i++) {
			final int b = _bytes.read();
			if (b < 0x80 || b > 0xBF) {
				_bytes.reset();
				return fromCp1252(b0);
			}
			cp = (cp << 6) | (b & 0x3F);
		}
		// overlong, surrogate or out-of-range sequences aren't UTF-8 either
		final int min = extra == 1 ? 0x80 : extra == 2 ? 0x800 : 0x10000;
		if (cp < min || cp > 0x10FFFF || (cp >= 0xD800 && cp <= 0xDFFF)) {
			_bytes.reset();
			return fromCp1252(b0);
		}
		return cp;
	}

	private int fromCp1252(final int b) {
		_repairs++;
		return new String(new byte[] { (byte) b }, CP1252).codePointAt(0);
	}
}
