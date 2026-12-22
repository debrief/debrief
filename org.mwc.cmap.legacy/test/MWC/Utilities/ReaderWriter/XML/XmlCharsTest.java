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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Characters XML 1.0 forbids, on save and on load (#5112, #5012, #442).
 */
public class XmlCharsTest {

	/** what a parser reads from the document: text of each "entry" element and its "note" attribute */
	private static List<String> parse(final Reader reader) throws Exception {
		final List<String> res = new ArrayList<>();
		final StringBuilder text = new StringBuilder();
		SafeXMLFactory.newSAXParser().parse(new InputSource(reader), new DefaultHandler() {
			@Override
			public void characters(final char[] ch, final int start, final int length) {
				text.append(ch, start, length);
			}

			@Override
			public void endElement(final String uri, final String localName, final String qName) {
				if ("entry".equals(qName)) {
					res.add(text.toString());
				}
			}

			@Override
			public void startElement(final String uri, final String localName, final String qName,
					final Attributes attributes) {
				text.setLength(0);
				if (attributes.getValue("note") != null) {
					res.add("@" + attributes.getValue("note"));
				}
			}
		});
		return res;
	}

	private static XmlCleaningReader reader(final byte[] bytes) throws IOException {
		return new XmlCleaningReader(new ByteArrayInputStream(bytes));
	}

	private static XmlCleaningReader reader(final String xml) throws IOException {
		return reader(xml.getBytes(StandardCharsets.UTF_8));
	}

	private static String readAll(final Reader reader) throws IOException {
		final StringWriter out = new StringWriter();
		reader.transferTo(out);
		return out.toString();
	}

	@Test
	public void testBareAmpersand() throws Exception {
		final XmlCleaningReader r = reader("<a><entry>fish & chips &amp; peas &lt; &#65;&#x42; &bogus</entry></a>");
		assertEquals(List.of("fish & chips & peas < AB &bogus"), parse(r));
		assertEquals(2, r.getRepairs());
	}

	@Test
	public void testCdataAndCommentsLeftAlone() throws Exception {
		final String xml = "<a><!-- a & b --><entry><![CDATA[x & y]]> & z</entry></a>";
		final XmlCleaningReader r = reader(xml);
		assertEquals("<a><!-- a & b --><entry><![CDATA[x & y]]> &amp; z</entry></a>", readAll(r));
		assertEquals(1, r.getRepairs());
	}

	@Test
	public void testClean() {
		final String ok = "plain text, tab\t newline\n £ ’ \uD83D\uDE00";
		assertSame(ok, XmlChars.clean(ok));
		assertNull(XmlChars.clean(null));
		// Word's line break (vertical tab) and page break become line breaks
		assertEquals("line one\nline two\npage", XmlChars.clean("line one\u000Bline two\u000Cpage"));
		// other control characters, a null and a lone surrogate go
		assertEquals("abcd", XmlChars.clean("a\u0000b\u0001c\uD800d\uFFFF"));
		assertFalse(XmlChars.isLegal(0xB));
		assertTrue(XmlChars.isLegal(0x10FFFF));
	}

	/**
	 * #5112: text pasted into a narrative can hold control characters. The
	 * current JDK refuses to save them, and older Debrief versions wrote them as
	 * "&#11;", which no parser accepts when the plot is reopened.
	 */
	@Test
	public void testDocumentSavedWithControlChars() throws Exception {
		final Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
		final Element root = doc.createElement("a");
		doc.appendChild(root);
		final Element entry = doc.createElement("entry");
		entry.setAttribute("note", "depth\u0000");
		entry.setTextContent("first\u000Bsecond\u0002");
		root.appendChild(entry);

		// the problem: unfiltered, the plot can't be saved
		assertThrows(javax.xml.transform.TransformerException.class, () -> write(doc));

		// and a file saved by an older version can't be parsed
		final String broken = "<a><entry note=\"depth&#0;\">first&#11;second&#x2;</entry></a>";
		boolean failed = false;
		try {
			SafeXMLFactory.newSAXParser().parse(new InputSource(new java.io.StringReader(broken)), new DefaultHandler());
		} catch (final org.xml.sax.SAXParseException e) {
			failed = true;
		}
		assertTrue(failed, "plain parser rejects the old file");

		// an old file like that now loads
		assertEquals(List.of("@depth", "first\nsecond"), parse(reader(broken)));

		// and cleaning before saving writes a valid file
		assertEquals(2, XmlChars.cleanTree(doc));
		final String fixed = write(doc);
		assertFalse(fixed.contains("&#"), fixed);
		assertEquals(List.of("@depth", "first\nsecond"),
				parse(new InputSource(new java.io.StringReader(fixed)).getCharacterStream()));
	}

	@Test
	public void testOtherEncodingAndBom() throws Exception {
		final byte[] latin = "<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?><a><entry>caf\u00E9</entry></a>"
				.getBytes(StandardCharsets.ISO_8859_1);
		assertEquals(List.of("caf\u00E9"), parse(reader(latin)));

		final byte[] body = "<a><entry>x</entry></a>".getBytes(StandardCharsets.UTF_8);
		final byte[] bom = new byte[body.length + 3];
		bom[0] = (byte) 0xEF;
		bom[1] = (byte) 0xBB;
		bom[2] = (byte) 0xBF;
		System.arraycopy(body, 0, bom, 3, body.length);
		assertEquals(List.of("x"), parse(reader(bom)));
	}

	/** #5012: a UTF-8 plot edited and saved as Windows-1252 */
	@Test
	public void testWindows1252Bytes() throws Exception {
		final String text = "Captain\u2019s log \u2018A\u2019 \u00C5 #1; ok";
		final byte[] bytes = ("<?xml version=\"1.0\" encoding=\"UTF-8\"?><a><entry>" + text + "</entry></a>")
				.getBytes(Charset.forName("windows-1252"));
		final XmlCleaningReader r = reader(bytes);
		assertEquals(List.of(text), parse(r));
		assertEquals(4, r.getRepairs());
	}

	@Test
	public void testWellFormedUnchanged() throws Exception {
		final String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<a b=\"1 &amp; 2\">\n\t<entry>\u00A3 \u2019 \u4E2D \uD83D\uDE00 &#169; &quot;q&quot;</entry>\n</a>\n";
		final XmlCleaningReader r = reader(xml);
		assertEquals(xml, readAll(r));
		assertEquals(0, r.getRepairs());
	}

	private static String write(final Document doc) throws Exception {
		final StringWriter out = new StringWriter();
		TransformerFactory.newInstance().newTransformer().transform(new DOMSource(doc), new StreamResult(out));
		return out.toString();
	}
}
