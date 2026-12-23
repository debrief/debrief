#!/usr/bin/env python3
"""Warn when a pull request changes UI code but its description has no screenshots.

It only warns: it never fails the build. The rule it backs is in
docs/updating-system-docs.md and the PR template.

Usage: screenshot_check.py CHANGED_FILES_LIST PR_BODY_FILE
Prints GitHub Actions ::warning lines and writes a short job summary when
GITHUB_STEP_SUMMARY is set. Exit status is always 0, except for bad arguments.
"""
import os
import re
import sys

# A path is UI code if any of its folders, or its file name, says so.
UI_FOLDERS = {"views", "view", "ui", "dialogs", "dialog", "wizards",
              "wizard", "editors", "editor", "preferences", "actions",
              "painters", "shapes", "canvas", "jfreechart", "icons", "images"}
UI_NAME = re.compile(
    r"(View|Dialog|Wizard|WizardPage|Editor|PreferencePage|Page|Painter|Renderer"
    r"|Canvas|Panel|Frame|Toolbar|Menu|Action|Chart|Plot|Tote|Ribbon)\w*\.java$")
UI_FILES = {"plugin.xml"}
UI_EXT = (".png", ".gif", ".ico", ".svg")

# Never UI code for this check: tests, build files, documents.
SKIP = re.compile(r"(^|/)(test|tests|test_data|test-libs|docs|specs|\.github)/"
                  r"|Test\w*\.java$|_Test\.java$|^org\.mwc\.debrief\.ui\.test/"
                  r"|\.md$")

# Evidence of a picture in the description.
PICTURE = re.compile(r"!\[[^\]]*\]\(|<img\s|github\.com/user-attachments/"
                     r"|/pr-screenshots/|\.(png|jpe?g|gif)\b", re.I)
# The author's word that nothing visible changed.
OPT_OUT = re.compile(r"no screenshots?\b[^\n]*:\s*\S", re.I)


def is_ui(path):
    if SKIP.search(path):
        return False
    parts = path.split("/")
    name = parts[-1]
    if name in UI_FILES or name.lower().endswith(UI_EXT):
        return True
    if any(p.lower() in UI_FOLDERS for p in parts[:-1]):
        return name.endswith((".java", ".xml", ".properties")) or name.lower().endswith(UI_EXT)
    if path.startswith("org.mwc.debrief.lite/src/main/") and name.endswith(".java"):
        return True
    return bool(UI_NAME.search(name))


def check(files, body):
    """Return the UI files if the warning applies, else an empty list."""
    ui = [f for f in files if is_ui(f)]
    if not ui or PICTURE.search(body or "") or OPT_OUT.search(body or ""):
        return []
    return ui


def main(argv):
    if len(argv) != 3:
        print(__doc__, file=sys.stderr)
        return 2
    with open(argv[1], encoding="utf-8") as fh:
        files = [line.strip() for line in fh if line.strip()]
    with open(argv[2], encoding="utf-8") as fh:
        body = fh.read()
    ui = check(files, body)
    if not ui:
        print("Screenshot check: nothing to warn about.")
        return 0
    shown = ", ".join(ui[:5]) + (f" and {len(ui) - 5} more" if len(ui) > 5 else "")
    msg = ("This PR changes UI code but its description has no screenshots. "
           "Add before and after pictures (see the PR template), or write "
           "'No screenshots: <reason>' if nothing visible changes. UI files: " + shown)
    print(f"::warning title=No screenshots::{msg}")
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as fh:
            fh.write("### No screenshots\n\n" + msg.replace("UI files: ", "\n\nUI files:\n\n- ")
                     .replace(", ", "\n- ") + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
