#!/usr/bin/env python3
"""Combine tutorial chapters, exported from Google Docs as PDF, into one PDF.

The published tutorials join several chapters behind a designed cover. For each
chapter this keeps the pages from its first numbered heading onwards, so the
chapter's own cover and contents go. It then replaces each page's header text
and page number, and adds one contents page (or more) with links, and bookmarks.
Letter pages are shown in an A4 window; nothing on them moves.

    pip install pypdf reportlab pillow
    python3 contribs/PyScripts/combine_tutorial.py --title "Advanced Analysis with Debrief" \\
        --cover published.pdf --out new.pdf chapter4.pdf [chapter5.pdf ...]

--cover is any PDF whose first page is the cover, normally the published one.
The cover isn't counted in the page numbers. The result is checked before the
script ends: it fails if a heading isn't on the page the contents give for it,
an internal link is broken, or page text was lost.
See docs/updating-user-docs.md.
"""
import argparse
import collections
import io
import re
import sys

import pypdf
from pypdf.annotations import Link
from pypdf.generic import (ContentStream, DecodedStreamObject, Fit,
                           IndirectObject, NameObject, RectangleObject)
from reportlab.lib.utils import ImageReader
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen import canvas

A4_W, A4_H = 595.28, 841.89
NAVY = (.114, .22, .376)
ROW, TOP, BOTTOM = 13.4, A4_H - 118, 70


def squash(text):
    return re.sub(r'[\W\u200b]', '', text)


def headings(reader):
    """Numbered headings, from the bookmarks that Google Docs exports."""
    found = []

    def walk(items):
        for item in items:
            if isinstance(item, list):
                walk(item)
                continue
            title = re.sub(r'[\u200b\s]+', ' ', item.title).strip()
            if re.match(r'\d', title):
                found.append((title, reader.get_destination_page_number(item),
                              float(item.top or 0)))
    walk(reader.outline)
    return found


def multiply(a, b):
    return (a[0] * b[0] + a[1] * b[2], a[0] * b[1] + a[1] * b[3],
            a[2] * b[0] + a[3] * b[2], a[2] * b[1] + a[3] * b[3],
            a[4] * b[0] + a[5] * b[2] + b[4], a[4] * b[1] + a[5] * b[3] + b[5])


def strip_header_and_number(writer, page):
    """Remove the header text (top right) and the page number (bottom right)."""
    height = float(page.mediabox.height)
    stream = ContentStream(page.get_contents(), writer)
    ctm = text = (1, 0, 0, 1, 0, 0)
    stack, kept, header, number = [], [], 0, 0
    for operands, operator in stream.operations:
        if operator == b'q':
            stack.append(ctm)
        elif operator == b'Q':
            ctm = stack.pop()
        elif operator == b'cm':
            ctm = multiply(tuple(map(float, operands)), ctm)
        elif operator == b'BT':
            text = (1, 0, 0, 1, 0, 0)
        elif operator == b'Tm':
            text = tuple(map(float, operands))
        elif operator == b'Td':
            text = multiply((1, 0, 0, 1, float(operands[0]), float(operands[1])), text)
        elif operator in (b'Tj', b'TJ'):
            x, y = multiply(text, ctm)[4:]
            if y > height - 40 and x > 300:
                header += 1
                continue
            if y < 45 and x > 370:
                number += 1
                continue
        kept.append((operands, operator))
    if not header or not number:
        sys.exit('Header or page number not found: has the page layout changed?')
    stream.operations = kept
    clean = DecodedStreamObject()
    clean.set_data(stream.get_data())
    page[NameObject('/Contents')] = writer._add_object(clean.flate_encode())


def find_logo(reader, pages):
    """The image that is on the most pages."""
    seen = collections.Counter()
    where = {}
    for number in pages:
        images = reader.pages[number]['/Resources'].get('/XObject', {})
        for name in images:
            ref = images.raw_get(name)
            key = getattr(ref, 'idnum', None)
            if key and images[name].get('/Subtype') == '/Image':
                seen[key] += 1
                where[key] = (number, name)
    number, name = where[seen.most_common(1)[0][0]]
    return ImageReader(reader.pages[number].images[name].image)


def drawn(width, height, draw):
    buffer = io.BytesIO()
    sheet = canvas.Canvas(buffer, pagesize=(width, height))
    draw(sheet)
    sheet.save()
    buffer.seek(0)
    return pypdf.PdfReader(buffer)


def furniture(sheet, width, height, title, number, total):
    sheet.setFillColorRGB(0, 0, 0)
    sheet.setFont('Body', 10)
    sheet.drawRightString(width - 54, height - 15, title)
    sheet.setFont('Bold', 9)
    sheet.drawRightString(width - 64, 23, f'Page {number} of {total}')


def split_rows(toc):
    """Split the contents rows into pages; returns (y, row) lists."""
    sheets, y = [[]], TOP
    for row in toc:
        y -= 4 if row[0] == 0 else 0
        if y < BOTTOM:
            sheets.append([])
            y = TOP
        sheets[-1].append((y, row))
        y -= ROW
    return sheets


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--title', required=True)
    parser.add_argument('--cover', required=True)
    parser.add_argument('--out', required=True)
    parser.add_argument('--fonts', default='/usr/share/fonts/truetype/liberation',
                        help='folder with LiberationSans-Regular.ttf and -Bold.ttf')
    parser.add_argument('chapters', nargs='+')
    args = parser.parse_args()
    pdfmetrics.registerFont(TTFont('Body', f'{args.fonts}/LiberationSans-Regular.ttf'))
    pdfmetrics.registerFont(TTFont('Bold', f'{args.fonts}/LiberationSans-Bold.ttf'))

    chapters, count, toc = [], 0, []
    for path in args.chapters:
        reader = pypdf.PdfReader(path)
        found = headings(reader)
        if not found:
            sys.exit(f'{path} has no numbered headings in its bookmarks')
        first = min(page for _, page, _ in found)
        chapters.append((reader, range(first, len(reader.pages))))
        toc += [(title.split()[0].count('.'), title, count + page - first, top)
                for title, page, top in found]
        count += len(reader.pages) - first
    sheets = split_rows(toc)
    total = len(sheets) + count
    logo = find_logo(*chapters[0])

    writer = pypdf.PdfWriter()
    writer.append(args.cover, pages=(0, 1), import_outline=False)

    for index, sheet_rows in enumerate(sheets):
        def draw(sheet, rows=sheet_rows, number=index + 1):
            sheet.drawImage(logo, 48.75, A4_H - 45, 135, 34.5, mask='auto')
            if number == 1:
                sheet.setFillColorRGB(*NAVY)
                sheet.setFont('Bold', 16)
                sheet.drawCentredString(A4_W / 2, A4_H - 92, 'Contents')
            furniture(sheet, A4_W, A4_H, args.title, number, total)
            for y, (level, heading, page, _) in rows:
                sheet.setFont('Body' if level else 'Bold', 10)
                sheet.drawString(54 + 18 * level, y, re.sub(r'^([\d.]+) ', r'\1  ', heading))
                sheet.drawRightString(A4_W - 54, y, str(page + len(sheets) + 1))
            sheet.setLineWidth(.6)
            sheet.line(54, 62, A4_W - 54, 62)
            sheet.setFont('Body', 10)
            sheet.drawCentredString(A4_W / 2, 46, 'DebriefNG Tutorials')
            sheet.setFillColorRGB(.067, .333, .8)
            sheet.drawCentredString(A4_W / 2, 32, 'www.debrief.info')
            sheet.linkURL('http://www.debrief.info', (A4_W / 2 - 40, 29, A4_W / 2 + 40, 42))
        writer.append(drawn(A4_W, A4_H, draw), import_outline=False)

    for reader, pages in chapters:
        writer.append(reader, pages=list(pages), import_outline=False)
    for index in range(count):
        page = writer.pages[1 + len(sheets) + index]
        width, height = float(page.mediabox.width), float(page.mediabox.height)
        strip_header_and_number(writer, page)
        number = len(sheets) + index + 1
        page.merge_page(drawn(width, height, lambda sheet: furniture(
            sheet, width, height, args.title, number, total)).pages[0])
        if width > 600:
            dx, dy = (width - A4_W) / 2, (A4_H - height) / 2
            for box in ('/MediaBox', '/CropBox', '/TrimBox', '/BleedBox', '/ArtBox'):
                if box == '/MediaBox' or box in page:
                    page[NameObject(box)] = RectangleObject([dx, -dy, width - dx, height + dy])

    parents = {}
    writer.add_outline_item('Contents', 1)
    for index, sheet_rows in enumerate(sheets):
        for y, (level, heading, page, top) in sheet_rows:
            target = 1 + len(sheets) + page
            fit = Fit.xyz(left=0, top=top or None)
            writer.add_annotation(1 + index, Link(
                rect=(54, y - 3, A4_W - 54, y + 10), target_page_index=target, fit=fit))
            parents[level] = writer.add_outline_item(
                heading, target, parent=parents.get(level - 1) if level else None, fit=fit)
    writer.add_metadata({'/Title': args.title})
    # not compress_identical_objects(): it dropped a colour profile that the
    # screenshots use, so they came out blank
    writer.write(args.out)
    check(args.out, toc, len(sheets), total, chapters)


def missing_objects(reader):
    """Objects that are referred to but aren't in the file."""
    missing, seen, queue = set(), set(), [reader.trailer]
    while queue:
        item = queue.pop()
        if isinstance(item, IndirectObject):
            if item.idnum in seen:
                continue
            seen.add(item.idnum)
            if item.idnum not in reader.xref.get(item.generation, {}) \
                    and item.idnum not in reader.xref_objStm:
                missing.add(item.idnum)
                continue
            item = item.get_object()
        if isinstance(item, dict):
            queue += [item.raw_get(key) for key in item]
        elif isinstance(item, list):
            queue += list(item)
    return sorted(missing)


def check(path, toc, contents_pages, total, chapters):
    result = pypdf.PdfReader(path)
    text = [page.extract_text() for page in result.pages]
    squashed = [squash(page) for page in text]
    problems = []
    listed = ''.join(squashed[1:1 + contents_pages])
    for _, heading, page, _ in toc:
        number = page + contents_pages + 1
        if squash(heading) not in squashed[number]:
            problems.append(f'"{heading}" is not on page {number}')
        if squash(heading) + str(number) not in listed:
            problems.append(f'"{heading}" is not in the contents with page {number}')
    for number in range(1, total + 1):
        if re.findall(r'Page\s*(\d+)\s*of\s*(\d+)', text[number]) != [(str(number), str(total))]:
            problems.append(f'wrong footer on page {number}')
    number = contents_pages
    for reader, pages in chapters:
        for source in pages:
            number += 1
            # a page may only lose its header text and its page number
            before = collections.Counter(squash(reader.pages[source].extract_text()))
            lost = sum((before - collections.Counter(squashed[number])).values())
            if lost > 60:
                problems.append(f'page {number} lost text')
    for index, page in enumerate(result.pages):
        for annotation in page.get('/Annots', []):
            annotation = annotation.get_object()
            target = annotation.get('/Dest') or annotation.get('/A', {}).get('/D')
            if isinstance(target, str) and target not in result.named_destinations:
                problems.append(f'broken link on page {index}')
    problems += [f'missing object {number}' for number in missing_objects(result)]
    if problems:
        sys.exit('\n'.join(problems))
    print(f'{path}: cover and {total} pages, {len(toc)} headings, all checks passed')


if __name__ == '__main__':
    main()
