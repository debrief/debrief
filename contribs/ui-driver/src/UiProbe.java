import java.util.*;
import java.util.concurrent.*;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.*;
import org.eclipse.swt.graphics.*;
import org.eclipse.swt.widgets.*;

/** Reports the workbench's widgets and menus as text, and picks menu items. */
public class UiProbe {
  private static final int MAX_ROWS = 400;
  private static final Deque<Menu> open = new ArrayDeque<>();
  private static boolean hooked;

  public static String run(final String line) throws Exception {
    final Display d = org.eclipse.ui.PlatformUI.getWorkbench().getDisplay();
    final String[] p = line.split("\t", -1);
    final StringBuilder out = new StringBuilder();
    final CountDownLatch done = new CountDownLatch(1);
    d.asyncExec(() -> {
      try {
        hook(d);
        exec(d, p, out);
      } catch (final Throwable e) {
        out.append("ERROR ").append(e);
      }
      done.countDown();
    });
    if (!done.await(20, TimeUnit.SECONDS)) {
      return "ERROR the UI thread is busy";
    }
    return out.toString();
  }

  private static void hook(final Display d) {
    if (!hooked) {
      hooked = true;
      d.addFilter(SWT.Show, UiProbe::menuShown);
      d.addFilter(SWT.Hide, e -> open.remove(e.widget));
    }
  }

  private static void menuShown(final Event e) {
    if (e.widget instanceof Menu m) {
      open.remove(m);
      open.push(m);
    }
  }

  private static void exec(final Display d, final String[] p, final StringBuilder out) {
    switch (p[0]) {
    case "tree" -> visible(d).forEach(s -> control(s, 0, out));
    case "menus" -> visible(d).stream().filter(s -> s.getMenuBar() != null).forEach(s -> menu(s.getMenuBar(), 0, out));
    case "popup" -> showPopup(out);
    case "pickmenu" -> pick(d, menuBar(d), p[1], out);
    case "pickpopup" -> pick(d, popup(), p[1], out);
    case "closepopup" -> closePopups();
    case "show" -> visible(d).stream().anyMatch(s -> show(s, p[1]));
    case "part" -> activePart(out);
    case "commands" -> commands(out);
    default -> out.append("ERROR unknown command ").append(p[0]);
    }
  }

  private static java.util.List<Shell> visible(final Display d) {
    return Arrays.stream(d.getShells()).filter(Shell::isVisible).toList();
  }

  private static Menu menuBar(final Display d) {
    Menu bar = null;
    for (final Shell s : visible(d)) {
      if (s.getMenuBar() != null) {
        bar = s.getMenuBar();
      }
    }
    return bar;
  }

  private static void showPopup(final StringBuilder out) {
    final Menu m = popup();
    if (m == null) {
      out.append("(no popup menu is open)");
    } else {
      menu(m, 0, out);
    }
  }

  private static void closePopups() {
    while (popup() != null) {
      open.pop().setVisible(false);
    }
  }

  private static void activePart(final StringBuilder out) {
    final var part = org.eclipse.ui.PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage().getActivePart();
    out.append(part == null ? "(none)" : part.getTitle()).append('\n');
  }

  /** scroll the tree item of this name into view */
  private static boolean show(final Control c, final String name) {
    if (!c.isVisible()) {
      return false;
    }
    if (c instanceof Tree t && showItem(t, name)) {
      return true;
    }
    if (c instanceof Composite k) {
      for (final Control child : k.getChildren()) {
        if (show(child, name)) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean showItem(final Tree t, final String name) {
    final Deque<TreeItem> todo = new ArrayDeque<>(Arrays.asList(t.getItems()));
    while (!todo.isEmpty()) {
      final TreeItem i = todo.pop();
      if (clean(i.getText(0)).equals(name)) {
        t.showItem(i);
        return true;
      }
      if (i.getExpanded()) {
        todo.addAll(Arrays.asList(i.getItems()));
      }
    }
    return false;
  }

  private static Menu popup() {
    open.removeIf(Widget::isDisposed);
    for (final Iterator<Menu> i = open.descendingIterator(); i.hasNext();) {
      final Menu m = i.next();
      if ((m.getStyle() & SWT.POP_UP) != 0) {
        return m;
      }
    }
    return null;
  }

  /** lazily filled menus fill themselves on Show, as they do when the user opens them */
  private static void fill(final Menu m) {
    if ((m.getStyle() & SWT.BAR) == 0 && !m.isVisible()) {
      m.notifyListeners(SWT.Show, new Event());
    }
  }

  private static void unfill(final Menu m) {
    if ((m.getStyle() & SWT.BAR) == 0 && !m.isVisible()) {
      m.notifyListeners(SWT.Hide, new Event());
      open.remove(m);
    }
  }

  private static String clean(final String s) {
    return s == null ? "" : s.replace("&", "").replace("\r", "").replace("\n", "\\n");
  }

  private static void menu(final Menu m, final int depth, final StringBuilder out) {
    fill(m);
    for (final MenuItem i : m.getItems()) {
      if ((i.getStyle() & SWT.SEPARATOR) != 0) {
        continue;
      }
      out.append("  ".repeat(depth)).append(clean(i.getText()).replace("\t", "  <")).append(i.getText().contains("\t") ? ">" : "");
      if (i.getMenu() != null) {
        out.append(" >");
      }
      if ((i.getStyle() & (SWT.CHECK | SWT.RADIO)) != 0) {
        out.append(i.getSelection() ? " (x)" : " ( )");
      }
      if (!i.isEnabled()) {
        out.append(" -");
      }
      out.append('\n');
      if (i.getMenu() != null) {
        menu(i.getMenu(), depth + 1, out);
      }
    }
    unfill(m);
  }

  private static void pick(final Display d, final Menu start, final String path, final StringBuilder out) {
    if (start == null) {
      out.append("ERROR no menu");
      return;
    }
    Menu m = start;
    final String[] parts = path.split("(?<! )>|>(?! )|\\s>\\s");
    for (int n = 0; n < parts.length; n++) {
      fill(m);
      final MenuItem hit = find(m, parts[n].trim());
      if (hit == null) {
        out.append("ERROR no item '").append(parts[n]).append("' in ").append(Arrays.stream(m.getItems()).map(UiProbe::name).toList());
        return;
      }
      if (n < parts.length - 1) {
        m = hit.getMenu();
      } else if (hit.isEnabled()) {
        press(d, hit);
      } else {
        out.append("ERROR '").append(path).append("' is disabled");
      }
    }
  }

  private static String name(final MenuItem i) {
    return clean(i.getText()).split("\t")[0].trim();
  }

  private static MenuItem find(final Menu m, final String name) {
    return Arrays.stream(m.getItems()).filter(i -> name(i).equals(name)).findFirst().orElse(null);
  }

  private static void press(final Display d, final MenuItem item) {
    if ((item.getStyle() & SWT.CHECK) != 0) {
      item.setSelection(!item.getSelection());
    } else if ((item.getStyle() & SWT.RADIO) != 0) {
      item.setSelection(true);
    }
    // later, not now: the action may open a dialog and not return until it closes
    d.asyncExec(() -> {
      final Event e = new Event();
      e.widget = item;
      e.display = d;
      e.type = SWT.Selection;
      item.notifyListeners(SWT.Selection, e);
    });
    d.timerExec(300, UiProbe::hidePopups);
  }

  private static void hidePopups() {
    while (!open.isEmpty()) {
      final Menu o = open.pop();
      if (!o.isDisposed() && (o.getStyle() & SWT.POP_UP) != 0) {
        o.setVisible(false);
      }
    }
  }

  private static void line(final StringBuilder out, final int depth, final String type, final String text, final String tip,
      final String extra, final Rectangle r) {
    out.append("  ".repeat(depth)).append(type);
    if (text != null) {
      out.append(" [").append(clean(text)).append(']');
    }
    if (tip != null && !tip.isEmpty()) {
      out.append(" <").append(clean(tip)).append('>');
    }
    if (extra != null && !extra.isEmpty()) {
      out.append(' ').append(extra);
    }
    if (r != null) {
      out.append(" @").append(r.x).append(',').append(r.y).append(' ').append(r.width).append('x').append(r.height);
    }
    out.append('\n');
  }

  private static Rectangle abs(final Control parent, final Rectangle r) {
    final Point p = parent.toDisplay(r.x, r.y);
    return new Rectangle(p.x, p.y, r.width, r.height);
  }

  private static void control(final Control c, final int depth, final StringBuilder out) {
    if (!c.isVisible()) {
      return;
    }
    final Rectangle r = c instanceof Shell ? c.getBounds() : abs(c.getParent(), c.getBounds());
    if (r.width <= 1 || r.height <= 1) {
      return;
    }
    int next = depth + 1;
    if (c instanceof ToolBar t) {
      toolBar(t, depth, out);
      next = depth;
    } else if (!textual(c, depth, out, r) && !valued(c, depth, out, r) && !holder(c, depth, out, r)) {
      next = other(c, depth, out, r);
    }
    if (c instanceof Composite k) {
      for (final Control child : k.getChildren()) {
        control(child, next, out);
      }
    }
  }

  private static String off(final Control c) {
    return c.isEnabled() ? "" : "-";
  }

  private static String tick(final boolean tickable, final boolean ticked) {
    if (!tickable) {
      return "";
    }
    return ticked ? "(x)" : "( )";
  }

  /** controls that are mostly a text */
  private static boolean textual(final Control c, final int depth, final StringBuilder out, final Rectangle r) {
    final String tip = c.getToolTipText();
    if (c instanceof Label l) {
      if (!l.getText().isEmpty()) {
        line(out, depth, "Label", l.getText(), tip, off(c), r);
      }
    } else if (c instanceof CLabel l) {
      line(out, depth, "Label", l.getText(), tip, off(c), r);
    } else if (c instanceof Text t) {
      line(out, depth, "Text", t.getText(), tip, (t.getEditable() ? "" : "read-only") + off(c), r);
    } else if (c instanceof StyledText t) {
      line(out, depth, "StyledText", t.getText(0, Math.max(0, Math.min(3000, t.getCharCount()) - 1)), tip, off(c), r);
    } else if (c instanceof Link t) {
      line(out, depth, "Link", t.getText(), tip, off(c), r);
    } else if (c instanceof Group t) {
      line(out, depth, "Group", t.getText(), tip, off(c), r);
    } else {
      return false;
    }
    return true;
  }

  /** controls that hold a choice or a number */
  private static boolean valued(final Control c, final int depth, final StringBuilder out, final Rectangle r) {
    final String tip = c.getToolTipText();
    if (c instanceof Button b) {
      button(b, depth, out, r);
    } else if (c instanceof Combo t) {
      line(out, depth, "Combo", t.getText(), tip, Arrays.toString(t.getItems()) + off(c), r);
    } else if (c instanceof CCombo t) {
      line(out, depth, "Combo", t.getText(), tip, Arrays.toString(t.getItems()) + off(c), r);
    } else if (c instanceof Spinner t) {
      line(out, depth, "Spinner", t.getText(), tip, t.getMinimum() + ".." + t.getMaximum() + off(c), r);
    } else if (c instanceof Scale t) {
      line(out, depth, "Scale", "" + t.getSelection(), tip, t.getMinimum() + ".." + t.getMaximum() + off(c), r);
    } else if (c instanceof Slider t) {
      line(out, depth, "Slider", "" + t.getSelection(), tip, t.getMinimum() + ".." + t.getMaximum() + off(c), r);
    } else if (c instanceof org.eclipse.swt.widgets.List t) {
      line(out, depth, "List", String.join(" | ", t.getItems()), tip, Arrays.toString(t.getSelection()), r);
    } else {
      return false;
    }
    return true;
  }

  /** controls that hold items or other controls */
  private static boolean holder(final Control c, final int depth, final StringBuilder out, final Rectangle r) {
    if (c instanceof Shell s) {
      line(out, depth, "Shell", s.getText(), null, s == s.getDisplay().getActiveShell() ? "active" : "", r);
    } else if (c instanceof CTabFolder t) {
      for (final CTabItem i : t.getItems()) {
        line(out, depth, "Tab", i.getText(), i.getToolTipText(), i == t.getSelection() ? "(selected)" : "", abs(t, i.getBounds()));
      }
    } else if (c instanceof TabFolder t) {
      for (final TabItem i : t.getItems()) {
        line(out, depth, "Tab", i.getText(), i.getToolTipText(), Arrays.asList(t.getSelection()).contains(i) ? "(selected)" : "", abs(t, i.getBounds()));
      }
    } else if (c instanceof Tree t) {
      tree(t, depth, out, r);
    } else if (c instanceof Table t) {
      table(t, depth, out, r);
    } else {
      return false;
    }
    return true;
  }

  /** anything else: a custom control gets a line, a plain container only if it has a tooltip. Returns its children's depth */
  private static int other(final Control c, final int depth, final StringBuilder out, final Rectangle r) {
    final Class<?> k = c.getClass();
    final String type = k.getSimpleName().isEmpty() ? k.getSuperclass().getSimpleName() : k.getSimpleName();
    final String tip = c.getToolTipText();
    final boolean custom = !(c instanceof Composite p) || !k.getName().startsWith("org.eclipse.") && p.getChildren().length == 0;
    if (custom || tip != null && !tip.isEmpty()) {
      line(out, depth, type, null, tip, off(c), r);
    }
    return custom ? depth + 1 : depth;
  }

  private static void button(final Button b, final int depth, final StringBuilder out, final Rectangle r) {
    final int st = b.getStyle();
    String type = "Button";
    if ((st & SWT.CHECK) != 0) {
      type = "Check";
    } else if ((st & SWT.RADIO) != 0) {
      type = "Radio";
    }
    final boolean tickable = (st & (SWT.CHECK | SWT.RADIO | SWT.TOGGLE)) != 0;
    line(out, depth, type, b.getText(), b.getToolTipText(), tick(tickable, b.getSelection()) + off(b), r);
  }

  private static void toolBar(final ToolBar t, final int depth, final StringBuilder out) {
    for (final ToolItem i : t.getItems()) {
      if ((i.getStyle() & SWT.SEPARATOR) == 0) {
        final boolean tickable = (i.getStyle() & (SWT.CHECK | SWT.RADIO)) != 0;
        line(out, depth, (i.getStyle() & SWT.DROP_DOWN) != 0 ? "ToolDrop" : "Tool", i.getText(), i.getToolTipText(),
            tick(tickable, i.getSelection()) + (i.isEnabled() ? "" : "-"), abs(t, i.getBounds()));
      }
    }
  }

  private static void tree(final Tree t, final int depth, final StringBuilder out, final Rectangle r) {
    final StringBuilder cols = new StringBuilder();
    for (final TreeColumn k : t.getColumns()) {
      cols.append(k.getText()).append(" | ");
    }
    line(out, depth, "Tree", cols.toString(), t.getToolTipText(), "", r);
    items(t, t.getItems(), new HashSet<>(Arrays.asList(t.getSelection())), depth + 1, out, new int[] {0});
  }

  private static void table(final Table t, final int depth, final StringBuilder out, final Rectangle r) {
    final StringBuilder cols = new StringBuilder();
    for (final TableColumn k : t.getColumns()) {
      cols.append(k.getText()).append(" | ");
    }
    line(out, depth, "Table", cols.toString(), t.getToolTipText(), t.getItemCount() + " rows", r);
    final boolean tickable = (t.getStyle() & SWT.CHECK) != 0;
    for (int i = 0; i < Math.min(60, t.getItemCount()); i++) {
      final TableItem k = t.getItem(i);
      line(out, depth + 1, "Row", row(k::getText, t.getColumnCount()), null,
          tick(tickable, k.getChecked()) + (t.isSelected(i) ? "*" : ""), abs(t, k.getBounds()));
    }
  }

  private interface Cell {
    String at(int i);
  }

  private static String row(final Cell cell, final int columns) {
    final StringBuilder s = new StringBuilder(cell.at(0));
    for (int i = 1; i < columns; i++) {
      s.append(" | ").append(cell.at(i));
    }
    return s.toString();
  }

  private static void items(final Tree t, final TreeItem[] items, final Set<TreeItem> selected, final int depth, final StringBuilder out, final int[] n) {
    for (final TreeItem i : items) {
      if (n[0]++ > MAX_ROWS) {
        return;
      }
      final Rectangle b = i.getBounds();
      final boolean seen = b.y >= 0 && b.y + b.height / 2 < t.getClientArea().height && b.height > 0;
      line(out, depth, "Item", row(i::getText, Math.max(1, t.getColumnCount())), null,
          (i.getItemCount() > 0 ? i.getExpanded() ? "v" : "+" : "") + ((t.getStyle() & SWT.CHECK) != 0 ? i.getChecked() ? "(x)" : "( )" : "") + (selected.contains(i) ? "*" : "") + (seen ? "" : " offscreen"), abs(t, b));
      if (i.getExpanded()) {
        items(t, i.getItems(), selected, depth + 1, out, n);
      }
    }
  }

  private static void commands(final StringBuilder out) {
    final var w = org.eclipse.ui.PlatformUI.getWorkbench();
    final var cs = w.getService(org.eclipse.ui.commands.ICommandService.class);
    for (final var c : cs.getDefinedCommands()) {
      String name;
      try {
        name = c.getName();
      } catch (final org.eclipse.core.commands.common.NotDefinedException e) {
        name = "?";
      }
      out.append(c.getId()).append('\t').append(name).append('\t').append(c.isHandled() ? "handled" : "-").append('\t').append(c.isEnabled() ? "enabled" : "-").append('\n');
    }
  }
}
