# Updating the user documentation

How and when to update the Reference Guide and the tutorials, for people and for Claude. Keep this file current: if a step here turns out to be wrong, fix it in the same pull request. The documents for developers and testers, such as the UI map and the specs, have their own rules, in [updating-system-docs.md](updating-system-docs.md).

## What there is

| Document | Source | Where users see it |
|---|---|---|
| **Reference Guide** (also called the user guide or user manual) | `org.mwc.debrief.help/docbook/ng_help.xml` (DocBook), with pictures in `docbook/figures/` | Debrief's *Help* menu; `DebriefNG.pdf` in the installed product; [the website](https://debrief.github.io/tutorial/index.html) |
| **Introduction to Debrief** tutorial, chapters 1 to 3 | Google Docs `01_…` to `03_…` | PDF in the installed product and on the website |
| **Advanced Analysis with Debrief** tutorial, chapter 4 | Google Doc `04_Tutorial_AdvancedAnalysis_v1.1` | The same |
| **TMA** tutorial, chapters 6 and 7 | Google Docs `06_…` and `07_…` (matched by title; compare them with the PDF before the first change). Chapter 7, semi-automatic TMA, describes a feature that has been removed | The same |

The Google Docs are in the maintainer's Drive, in the folder `Tutorial/2018_tutorial`. Where there are two versions of one, use the newer. Chapter 5, on scripting, is retired, because scripting has been removed from Debrief (#5270).

The website is the repository [debrief/debrief.github.io](https://github.com/debrief/debrief.github.io). Merging to its `master` branch publishes.

## When to update

| Change | Reference Guide | Tutorial | `RELEASE_NOTES.md` |
|---|---|---|---|
| New or changed feature, menu, dialog or preference | Yes | Only if it changes a step the tutorial teaches, or the maintainer asks for a new section | Yes |
| New or changed file format, or REP line | Yes, in the file formats chapter, with an example. Add a sample file if it helps, and list it in `SAMPLE_DATA.md` | As above | Yes |
| Feature removed | Remove its text, pictures and links | Remove the section, and any sentence that leads to it | Yes |
| Bug fix | Only if the guide describes the old behaviour | No | Yes |
| Refactoring, tests, build | No | No | No, unless users notice |

- Change the Reference Guide and the release notes **in the same pull request as the code**.
- The tutorials are for learning, and the Reference Guide is for looking things up. Put full lists of options in the guide, and have the tutorial point to it.
- Update a tutorial once the feature works in a build, because every step has to be tried.
- **Publish to the website only after the release that has the feature.** Until then, keep the website pull request open and say so in its title.

## Reference Guide

1. Find the section in `ng_help.xml` by its title or `xml:id`. The `xml:id` of a chapter or section becomes a page name or link on the website, so don't rename one.
2. Copy the mark-up of a neighbouring section: `<sect2 xml:id="…">`, `<guimenuitem>`, `<screen>`, `<indexterm>`. Give a new section an index entry. The file is UTF-8.
3. Put pictures in `docbook/figures/`, as PNG.
4. Check it and build it, with JDK 25. This takes about a minute:

   ```bash
   xmllint --noout org.mwc.debrief.help/docbook/ng_help.xml
   ./mvnw -q -pl org.mwc.debrief.targetplatforms,org.mwc.debrief.help generate-resources
   ```

   The HTML is in `org.mwc.debrief.help/html/legacy/`, and the PDF is `org.mwc.cmap.combined.feature/root_installs/DebriefNG.pdf`. Both are git-ignored, and every build makes them again. Warnings about overflowing lines are normal. An "Unresolved ID reference" to something that you added is a mistake.
5. Look at the new section in the PDF. Wide tables and long `<screen>` lines are what usually goes wrong.

The product needs nothing more. To update the website after a release, copy `html/legacy/` over `tutorial/` in the website repository, leaving out the empty `html` folder, and copy `DebriefNG.pdf` to `library/`. Some pages there no longer exist in the guide, such as `ScriptCookbook.html` and `dis_*.html`: check for links to a page before you remove it.

## Tutorials

### 1. Edit the Google Doc

The Google Doc is the only source. Don't edit the PDF, and don't keep a separate Word copy.

- Follow the style of the sections around it: a short introduction, a list of the tasks, then numbered steps with a tick box beside each one. Menu names, buttons and file names are bold.
- Number the headings by hand (`4.6`, `4.6.1`), and renumber the ones that follow.
- Use the names in the current build. Older text says *Navigator* where Debrief now says *Project Explorer*.
- If a section needs a certain version, start it with "**Note:** You need Debrief 3.3.0 or later for this section."
- **Try every step in a real build**, with the sample data that users get, and take the pictures from it. The driver in [contribs/ui-driver](../contribs/ui-driver) and the [UI map](testing/ui-map/README.md) help with that.
- Refresh the document's contents list afterwards (in Google Docs, click it and press the refresh button). Claude can't do that part.

Claude edits the document through the Google Docs connector. The connector can only insert a picture from a web address. Upload a Word file holding the pictures to Drive as a Google Doc, read it back, and use the `contentUri` of each picture.

### 2. Build the PDF

1. Export each chapter from Google Docs as PDF.
2. Combine them. The cover comes from the published PDF:

   ```bash
   pip install pypdf reportlab pillow
   python3 contribs/PyScripts/combine_tutorial.py \
     --title "Advanced Analysis with Debrief" \
     --cover org.mwc.cmap.combined.feature/root_installs/AdvancedAnalysisWithDebrief_4-5.pdf \
     --out new.pdf chapter4.pdf
   ```

   The script leaves out each chapter's own cover and contents, numbers the pages, and adds one contents list with links. It fails if a heading, page number or link is wrong, or if part of the file is missing.
3. Look at every page. The script can't tell whether a page looks right.

It has been used on chapters 4 and 5. If it stops because it can't find the header or page number in another chapter, that chapter's layout differs, and the positions in `strip_header_and_number` need adjusting.

### 3. Publish it in both places

Keep the file names, even `AdvancedAnalysisWithDebrief_4-5.pdf`, because other pages link to them.

| Copy | When |
|---|---|
| `org.mwc.cmap.combined.feature/root_installs/` in this repository, which goes into the installed product | Before the release that has the feature |
| `library/` in debrief/debrief.github.io | After that release |
