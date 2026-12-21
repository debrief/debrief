/*******************************************************************************
 * Debrief - the Open Source Maritime Analysis Application
 * http://debrief.info
 *
 * (C) 2000-2020, Deep Blue C Technology Ltd
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html)
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *******************************************************************************/

package Debrief.GUI.Tote.Swing;

// Copyright MWC 1999, Debrief 3 Project

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import Debrief.GUI.Tote.StepControl;
import Debrief.GUI.Tote.Painters.PainterManager;
import MWC.GUI.Editable;
import MWC.GUI.Layers;
import MWC.GUI.PlainChart;
import MWC.GUI.StepperListener;
import MWC.GUI.ToolParent;
import MWC.GUI.Properties.Swing.SwingPropertiesPanel;
import MWC.GUI.Tools.Swing.MyMetalToolBarUI;
import MWC.GUI.Tools.Swing.RepeaterButton;
import MWC.GenericData.HiResDate;

public final class SwingStepControl extends StepControl implements java.awt.event.ActionListener {
	static final class FakeEvent extends AbstractAction {
		/**
		 *
		 */
		private static final long serialVersionUID = 1L;

		final JButton _mySource;

		public FakeEvent(final JButton source) {
			_mySource = source;
		}

		@Override
		public final void actionPerformed(final ActionEvent e) {
			_mySource.doClick();
		}

	}

	public static final class ImageCheckbox extends JCheckBox {
		/**
		 *
		 */
		private static final long serialVersionUID = 1L;

		public ImageCheckbox(final String name, final String theIcon, final String selectedIcon) {

			final java.lang.ClassLoader loader = getClass().getClassLoader();
			java.net.URL iconURL = null;
			java.net.URL selectedIconURL = null;

			if (loader != null) {
				iconURL = loader.getResource(theIcon);
				selectedIconURL = loader.getResource(selectedIcon);
				if (iconURL != null)
					setIcon(new ImageIcon(iconURL));
				if (selectedIconURL != null)
					setSelectedIcon(new ImageIcon(selectedIconURL));
			}

			// see if we failed to find icon
			if (iconURL == null)
				setText(name);

			setBorderPainted(false);
			setToolTipText(name);

			this.setName(name);

			// update the UI to show just a line instead of a raised border
			setBorder(new CompoundBorder(BorderFactory.createEtchedBorder(),
					BorderFactory.createEmptyBorder(1, 1, 1, 1)));

			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(final MouseEvent e) {
					setBorderPainted(true);
				}

				@Override
				public void mouseExited(final MouseEvent e) {
					setBorderPainted(false);
				}
			});
		}
	}

	public static final class ImageToggleButton extends JToggleButton {
		/**
		 *
		 */
		private static final long serialVersionUID = 1L;

		public ImageToggleButton(final String name, final String theIcon) {

			final java.lang.ClassLoader loader = getClass().getClassLoader();
			java.net.URL iconURL = null;

			if (loader != null) {
				iconURL = loader.getResource(theIcon);
				if (iconURL != null)
					setIcon(new ImageIcon(iconURL));

			}

			// see if we failed to find icon
			if (iconURL == null)
				setText(name);

			setBorderPainted(false);
			setToolTipText(name);

			this.setName(name);

			// update the UI to show just a line instead of a raised border
			setBorder(new CompoundBorder(BorderFactory.createEtchedBorder(),
					BorderFactory.createEmptyBorder(1, 1, 1, 1)));

			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(final MouseEvent e) {
					setBorderPainted(true);
				}

				@Override
				public void mouseExited(final MouseEvent e) {
					setBorderPainted(false);
				}
			});
		}
	}

	// ///////////////////////////////////////////////////////////
	// nested classes
	// ///////////////////////////////////////////////////////////
	static final class myJButton extends JButton {
		/**
		 *
		 */
		private static final long serialVersionUID = 1L;

		public myJButton(final String name, final String theIcon) {
			// load the icon first
			final java.lang.ClassLoader loader = getClass().getClassLoader();
			java.net.URL myURL = null;
			if (loader != null) {
				myURL = loader.getResource(theIcon);
				if (myURL != null)
					setIcon(new ImageIcon(myURL));
			}

			super.setName(name);

			// see if we failed to find icon
			if (myURL == null)
				setText(name);

			setBorderPainted(false);
			setToolTipText(name);
			setMargin(new Insets(0, 0, 0, 0));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(final MouseEvent e) {
					setBorderPainted(true);
				}

				@Override
				public void mouseExited(final MouseEvent e) {
					setBorderPainted(false);
				}
			});
		}
	}

	private static boolean amRunning = false;

	// ///////////////////////////////////////////////////////////
	// member variables
	// //////////////////////////////////////////////////////////
	private JToolBar _theToolbar;

	private JButton _smallFwd;

	private JButton _smallBwd;

	private JButton _largeFwd;

	private JButton _largeBwd;

	private JButton _editStepBtn;

	private JButton _showLayerMgrBtn;

	private JButton _startBtn;

	private JButton _endBtn;

	private JLabel _timeTxt;

	private SwingPropertiesPanel _theEditor;

	JToggleButton _autoBtn;

	@SuppressWarnings("rawtypes")
	JComboBox _thePainterSelector;

	/**
	 * slider to move quickly through the time period
	 */
	private JSlider _timeSlider;

	/**
	 * keep a reference to the listener for the combo box, so that we can later
	 * delete it
	 */
	private ActionListener _comboListener;

	/**
	 * keep a reference to the listener for the button, so that we can later delete
	 * it
	 */
	private ActionListener _stepActionListener;

	/**
	 * keep a reference to the listener for the button, so that we can later delete
	 * it
	 */
	private ActionListener _paintActionListener;

	/**
	 * keep a reference to the listener for the button, so that we can later delete
	 * it
	 */
	private ActionListener _filterActionListener;

	/**
	 * keep a reference to the listener for the combo box, so that we can later
	 * delete it
	 */
	private ItemListener _itemListener;

	// button for the filter
	private JButton _filterBtn;

	/**
	 * the data we need for the time filter
	 */
	private Layers _theData;

	/**
	 * the chart we need for the time filter
	 */
	private PlainChart _theChart;

	/**
	 * the undo buffer
	 */
	private MWC.GUI.Undo.UndoBuffer _theUndoBuffer;

	/**
	 * whether our time slider is running in milli or microseconds
	 */
	private boolean _sliderInMicros;

	/**
	 * the session name, used when we float our toolbar
	 */
	protected final MyMetalToolBarUI.ToolbarOwner _owner;

	/**
	 * busy flag. When we get a newTime instruction, we update the time and the
	 * slider position. Updating the slider position was firing a time-changed type
	 * event - so time gets called twice. we don't want that. So, when we are
	 * processing a time change we set _updatingForm to true, so that we know to
	 * ignore any slider position updates. cool.
	 */
	boolean _updatingForm = false;

	/*****************************************************************************
	 * TIME SLIDER MANAGEMENT BITS
	 ****************************************************************************/

	// ///////////////////////////////////////////////////////////
	// constructor
	// //////////////////////////////////////////////////////////
	public SwingStepControl(final SwingPropertiesPanel theEditor, final Layers theData, final PlainChart theChart,
			final MWC.GUI.Undo.UndoBuffer theBuffer, final MyMetalToolBarUI.ToolbarOwner owner,
			final ToolParent theParent) {

		super(theParent, Color.white);

		_theEditor = theEditor;

		_theData = theData;

		_theChart = theChart;

		_theUndoBuffer = theBuffer;

		_owner = owner;

		initForm();

		formatTimeText();

	}

	/**
	 * one of our edit buttons has been pressed
	 */
	@Override
	public final void actionPerformed(final java.awt.event.ActionEvent p1) {

		if (amRunning) {
			MWC.Utilities.Errors.Trace.trace("Hey, we're busy!");
			return;
		}

		// indicate that we are busy
		amRunning = true;

		try {

			// get the name of the control
			boolean fwd = true;
			boolean large = true;
			final JButton b = (JButton) p1.getSource();

			// first sort out which set it is
			if ((b == _startBtn) || (b == _endBtn)) {
				if (b == _startBtn) {
					super.gotoStart();
				} else
					super.gotoEnd();
			} else {
				if (b == _largeBwd) {
					fwd = false;
					large = true;
				}
				if (b == _smallBwd) {
					fwd = false;
					large = false;
				}
				if (b == _smallFwd) {
					fwd = true;
					large = false;
				}
				if (b == _largeFwd) {
					fwd = true;
					large = true;
				}

				_goingForward = fwd;
				_largeSteps = large;

				super.doStep(fwd, large);
			}

		} catch (final Exception e) {
			MWC.Utilities.Errors.Trace.trace(e);
		}

		amRunning = false;
	}

	/**
	 * add a single keystroke handler
	 */
	private void assignThisKeystrokeHandler(final JComponent component, final JButton source, final int keyCode,
			final int modifier) {
		final KeyStroke newKeyStroke = KeyStroke.getKeyStroke(keyCode, modifier);
		component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(newKeyStroke, source);
		component.getActionMap().put(source, new FakeEvent(source));

	}

	// ///////////////////////////////////////////////////////////
	// member functions
	// //////////////////////////////////////////////////////////
	@Override
	public final void closeMe() {
		// get the parent to close itself
		super.closeMe();

		// and clear the dangling references to the undo buffer
		if (_theUndoBuffer != null) {
			_theUndoBuffer.close();
			_theUndoBuffer = null;
		}

		// now the GUI components
		if (_theToolbar != null) {
			_theToolbar.removeAll();
			_theToolbar = null;
		}

		_thePainterSelector.removeActionListener(_comboListener);
		_thePainterSelector = null;
		_comboListener = null;

		_autoBtn.removeItemListener(_itemListener);
		_itemListener = null;
		_autoBtn = null;

		_filterBtn.removeActionListener(_filterActionListener);
		_filterBtn = null;
		_filterActionListener = null;

		_editStepBtn.removeActionListener(_stepActionListener);
		_editStepBtn = null;
		_stepActionListener = null;

		_showLayerMgrBtn.removeActionListener(_paintActionListener);
		_paintActionListener = null;
		_showLayerMgrBtn = null;

		_theData = null;
		_theChart = null;
		_theEditor = null;
		_timeFilter = null;
		_theUndoBuffer = null;
		_timeSlider = null;

	}

	/**
	 * add keystroke handlers
	 */
	private void createKeystrokeHandlers() {
		assignThisKeystrokeHandler(_theToolbar, _startBtn, KeyEvent.VK_HOME, InputEvent.SHIFT_MASK);
		assignThisKeystrokeHandler(_theToolbar, _largeBwd, KeyEvent.VK_PAGE_UP, InputEvent.SHIFT_MASK);
		assignThisKeystrokeHandler(_theToolbar, _smallBwd, KeyEvent.VK_PAGE_UP, 0);
		assignThisKeystrokeHandler(_theToolbar, _endBtn, KeyEvent.VK_END, InputEvent.SHIFT_MASK);
		assignThisKeystrokeHandler(_theToolbar, _largeFwd, KeyEvent.VK_PAGE_DOWN, InputEvent.SHIFT_MASK);
		assignThisKeystrokeHandler(_theToolbar, _smallFwd, KeyEvent.VK_PAGE_DOWN, 0);

		// assignThisKeystrokeHandler(_theToolbar, _startBtn, KeyEvent.VK_HOME);
		// assignThisKeystrokeHandler(_theToolbar, _largeBwd, KeyEvent.VK_UP);
		// assignThisKeystrokeHandler(_theToolbar, _smallBwd, KeyEvent.VK_LEFT);
		// assignThisKeystrokeHandler(_theToolbar, _endBtn, KeyEvent.VK_END);
		// assignThisKeystrokeHandler(_theToolbar, _largeFwd, KeyEvent.VK_DOWN);
		// assignThisKeystrokeHandler(_theToolbar, _smallFwd, KeyEvent.VK_RIGHT);

	}

	/**
	 * actually create the time toolbox#
	 */
	private void createToolbox() {
		if (_timeFilter == null) {
			// create the filter panel
			_timeFilter = new Debrief.GUI.Tote.Swing.TimeFilter.TimeEditorPanel(_theEditor, _theData, _theChart, this,
					_theUndoBuffer);
		}
	}

	/**
	 * set the automatic mode as indicated
	 *
	 * @param go boolean whether to go auto or not
	 */
	private void doAuto(final boolean go) {

		if (go)
			startTimer();
		else
			stopTimer();
	}

	/**
	 * edit step button has been pressed (even though we don't actually implement
	 * this button any more
	 */
	@Override
	public void doEditPainter() {
		// has the editor been assigned?
		if (_theToolbar != null) {
			// can we get the painter
			final StepperListener painter = super.getCurrentPainter();
			if (painter instanceof Editable) {
				final Editable el = (Editable) painter;
				if (el.hasEditor()) {
					final Editable.EditorType et = el.getInfo();
					_theEditor.addEditor(et, null);
				}
			}

		}
	}

	/**
	 * edit step button has been pressed
	 */
	void doEditStep() {
		// has the editor been assigned?
		if (_theToolbar != null) {
			// get our edit info
			final Editable.EditorType et2 = getInfo();
			// and open it in the panel
			_theEditor.addEditor(et2, null);
		}
	}

	/**
	 * handler for filter button being pressed
	 */
	void doFilter() {
		createToolbox();

		// and show it
		_theEditor.show(_timeFilter);

	}

	/**
	 * edit step button has been pressed
	 */
	void doShowLayerManager() {
		// do we have our information?
		final MWC.GUI.Tools.Operations.ShowLayers shower = new MWC.GUI.Tools.Operations.ShowLayers(null, null,
				_theEditor, _theData);

		shower.execute();
	}

	/**
	 * method to reformat stepper text
	 */
	@Override
	protected final void formatTimeText() {
		final Font ft = _timeTxt.getFont();
		final Font fNew = new Font(ft.getName(), ft.getStyle(), _fontSize);
		_timeTxt.setFont(fNew);
	}

	public final java.awt.Component getPanel() {
		return _theToolbar;
	}

	/**
	 * return the property panel we were informed about at initialisation
	 */
	@Override
	protected final MWC.GUI.Properties.PropertiesPanel getPropertiesPanel() {
		return _theEditor;
	}

	/**
	 * find out what the current time is, according to the slider
	 *
	 * @return hi-res date value
	 */
	private HiResDate getSliderDate() {
		HiResDate res = null;

		if ((_timeSlider != null) && (getStartTime() != null)) {
			long curValue = _timeSlider.getValue();

			if (!_sliderInMicros) {
				curValue *= 1000;
			}

			final long newDate = getStartTime().getMicros() + curValue;

			res = new HiResDate(0, newDate);
		}
		return res;
	}

	// retrieve the time currently set in the toolbox
	@Override
	public final HiResDate getToolboxEndTime() {
		HiResDate res = null;
		if (_timeFilter != null) {
			res = _timeFilter.getEndTime();
		}
		return res;
	}

	// retrieve the time currently set in the toolbox
	@Override
	public final HiResDate getToolboxStartTime() {
		HiResDate res = null;
		if (_timeFilter != null) {
			res = _timeFilter.getStartTime();
		}
		return res;
	}

	@Override
	@SuppressWarnings("rawtypes")
	protected final void initForm() {
		_theToolbar = new JToolBar();
		_theToolbar.setFloatable(true);
		// correct the UI for the component - the real one doesn't make the toolbar
		// stay on top!
		_theToolbar.setUI(new MWC.GUI.Tools.Swing.MyMetalToolBarUI(_owner));
		_theToolbar.setBorderPainted(true);
		_theToolbar.setLayout(new BorderLayout());
		_theToolbar.setName("Time controls");

		// create containers for the two rows of buttons
		final JPanel _topRow = new JPanel();
		final JPanel _bottomRow = new JPanel();
		final JPanel _middleRow = new JPanel();
		_middleRow.setLayout(new BorderLayout());
		_theToolbar.add("North", _topRow);
		_theToolbar.add("Center", _middleRow);
		_theToolbar.add("South", _bottomRow);

		// now create the time slider, and listen to it...
		_timeSlider = new JSlider(0, 100);
		_timeSlider.setToolTipText("Drag this to quickly move through time period");
		_timeSlider.setMinimum(0);

		_middleRow.add("Center", _timeSlider);
		_timeSlider.addChangeListener(new ChangeListener() {
			@Override
			public void stateChanged(final ChangeEvent e) {
				if (!_updatingForm) {
					// process the slider
					newSliderTime();
				}
			}
		});

		final FlowLayout lm = new FlowLayout();
		lm.setVgap(0);
		lm.setHgap(0);
		_topRow.setLayout(lm);

		final FlowLayout lm2 = new FlowLayout();
		lm2.setVgap(0);
		lm2.setHgap(0);
		_bottomRow.setLayout(lm2);

		// reduce the size of the inserts for between the two components of the
		// toolbar
		_theToolbar.setMargin(new Insets(0, 0, 0, 0));

		// create the edit button
		_editStepBtn = new myJButton("Properties", "images/list.png");
		_stepActionListener = new ActionListener() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				doEditStep();
			}
		};
		_editStepBtn.addActionListener(_stepActionListener);

		// create the manual/auto button
		_autoBtn = new ImageToggleButton("Auto", "images/clock.png");
		_autoBtn.setSelected(false);
		_itemListener = new ItemListener() {
			@Override
			public void itemStateChanged(final ItemEvent e) {
				doAuto(_autoBtn.isSelected());
			}
		};
		_autoBtn.addItemListener(_itemListener);
		_autoBtn.setToolTipText("Step Automatically");

		// create the layer manager viewer button
		_showLayerMgrBtn = new myJButton("View Layer Manager", "images/outline.png");
		_paintActionListener = new ActionListener() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				doShowLayerManager();
			}
		};
		_showLayerMgrBtn.addActionListener(_paintActionListener);

		// create the simple buttons
		_startBtn = new myJButton("First", "images/media_beginning.png");
		_largeBwd = new RepeaterButton("Large bwd", "images/media_back.png");
		_smallBwd = new RepeaterButton("Step bwd", "images/media_rewind.png");

		_timeTxt = new JLabel("-----", SwingConstants.CENTER);
		_timeTxt.setName("Time Text");
		_smallFwd = new RepeaterButton("Step fwd", ("images/media_fast_forward.png"));
		_largeFwd = new RepeaterButton("Large fwd", "images/media_forward.png");
		_endBtn = new myJButton("Last", "images/media_end.png");

		// add the buttons to the step panel
		_bottomRow.add(_editStepBtn);
		_bottomRow.add(_autoBtn);

		_thePainterSelector = new JComboBox();
		_thePainterSelector.setName("PainterSelector");
		// create our own (internal listener) for the combo box
		_comboListener = new ActionListener() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				setPainter((String) _thePainterSelector.getSelectedItem());
			}
		};
		_thePainterSelector.addActionListener(_comboListener);
		_thePainterSelector.setToolTipText("Current Display Mode");

		// the filtering support
		_filterBtn = new myJButton("Filter", "images/filter.png");
		_filterBtn.setToolTipText("Track & Time toolbox");
		_filterActionListener = new ActionListener() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				doFilter();
			}
		};
		_filterBtn.addActionListener(_filterActionListener);

		_bottomRow.add(_thePainterSelector);
		_bottomRow.add(_filterBtn);
		_bottomRow.add(_showLayerMgrBtn);

		// now the left hand time step buttons
		_topRow.add(_startBtn);
		_topRow.add(_largeBwd);
		_topRow.add(_smallBwd);

		// add the other components
		_topRow.add(_timeTxt);

		// put the left hand components in
		_topRow.add(_smallFwd);
		_topRow.add(_largeFwd);
		_topRow.add(_endBtn);

		// and the event handlers
		_startBtn.addActionListener(this);
		_largeBwd.addActionListener(this);
		_smallBwd.addActionListener(this);
		_smallFwd.addActionListener(this);
		_largeFwd.addActionListener(this);
		_endBtn.addActionListener(this);

		// register the (fake) event handlers
		createKeystrokeHandlers();

	}

	void newSliderTime() {
		// calculate the new time
		final HiResDate currentSliderTime = getSliderDate();

		if (currentSliderTime != null) {
			// and update our control to reflect this
			changeTime(currentSliderTime);
		}
	}

	/**
	 * register with the painter manager
	 */
	@Override
	protected final void painterIsDefined() {
		_thePainterManager.addPropertyChangeListener(this);

		// add ourselves as a listener to the Editable object, which is favoured
		// over the above.
		_thePainterManager.getInfo().addPropertyChangeListener(this);

	}

	/**
	 * prepare the list of painters in the ComboBox
	 */
	@SuppressWarnings("unchecked")
	private void prepareComboBox() {
		if (_thePainterSelector.getItemCount() > 0) {
			// clear the list
			_thePainterSelector.removeAllItems();
		}

		// check that the painter manager has been defined
		if (_thePainterManager == null)
			return;

		// get rid of the current listener for the paint selector
		_thePainterSelector.removeActionListener(_comboListener);

		// get the list of new items
		final String[] items = PainterManager.getListeners();

		// step through the list
		if (items != null) {
			for (int i = 0; i < items.length; i++) {
				// add the items
				_thePainterSelector.addItem(items[i]);
			}

			// set the current item
			_thePainterSelector.setSelectedItem(_thePainterManager.getDisplay());

		}

		_thePainterSelector.addActionListener(_comboListener);
	}

	@Override
	public final void propertyChange(final java.beans.PropertyChangeEvent p1) {
		// pass to the arent
		super.propertyChange(p1);

		// update the combo box: refresh the list and reset the currently
		// selected item
		prepareComboBox();
	}

	/**
	 * have a look at the range, and decide if we are running in milli or micro
	 * second resolution
	 */
	private final void resetTimeSlider() {
		// do we know our limits?
		if ((getStartTime() != null) && (getEndTime() != null)) {
			// yes - initialise the ranges
			final long range = getEndTime().getMicros() - getStartTime().getMicros();

			if (range > 0) {
				// remember that we are updating the form. don't bother processing state
				// changed events for a bit
				_updatingForm = true;

				if (range < Integer.MAX_VALUE) {
					_timeSlider.setMaximum((int) range);
					_timeSlider.setEnabled(true);
					_sliderInMicros = true;
				} else {
					final long rangeMillis = range / 1000;
					if (rangeMillis < Integer.MAX_VALUE) {
						// ok, we're going to run in millisecond resolution
						_timeSlider.setMaximum((int) rangeMillis);
						_sliderInMicros = false;
						_timeSlider.setEnabled(true);
					} else {
						// hey, we must be running in microseconds
						_timeSlider.setEnabled(false);
					}
				}

				// ok. just sort out the step size when the user clicks on the slider
				int smallTick;
				int largeTick;
				int NUM_MILLIS_FOR_STEP;
				if (_sliderInMicros) {
					NUM_MILLIS_FOR_STEP = 500;
					smallTick = NUM_MILLIS_FOR_STEP * 1000;
				} else {
					NUM_MILLIS_FOR_STEP = 1000 * 60 * 1;
					smallTick = NUM_MILLIS_FOR_STEP * 1000;
				}
				largeTick = smallTick * 10;

				_timeSlider.setMinorTickSpacing(smallTick);
				_timeSlider.setMajorTickSpacing(largeTick);

				// ok, we've finished updating the form. back to normal processing
				_updatingForm = false;
			}
		}
	}

	@Override
	public void setEndTime(final HiResDate val) {
		super.setEndTime(val);

		resetTimeSlider();
	}

	private void setSliderDate(final HiResDate newDate) {

		long offset = newDate.getMicros() - getStartTime().getMicros();

		if (!_sliderInMicros) {
			offset /= 1000;
		}

		_timeSlider.setValue((int) offset);

	}

	@Override
	public void setStartTime(final HiResDate val) {
		super.setStartTime(val);

		resetTimeSlider();
	}

	/**
	 * set the time in the start slider in the toolbox
	 */
	@Override
	public final void setToolboxEndTime(final HiResDate val) {
		// do we have our toolbox?
		createToolbox();

		_timeFilter.setFinishTime(val);

		// and remember
		this.setEndTime(val);
	}

	/**
	 * set the time in the start slider in the toolbox
	 */
	@Override
	public final void setToolboxStartTime(final HiResDate val) {
		// do we have our filter?
		createToolbox();

		_timeFilter.setStartTime(val);

		// and remember to set our own time
		this.setStartTime(val);
	}

	/**
	 * respond to update event as triggered by GUI-independent parent
	 */
	@Override
	public final void updateForm(final HiResDate DTG) {
		final String newTime = getNewTime(DTG);
		_timeTxt.setText(newTime);

		// and update the slider to reflect this new time
		if (!_timeSlider.getValueIsAdjusting()) {
			// do we know our start time yet?
			if (getStartTime() != null) {
				_updatingForm = true;
				setSliderDate(DTG);
				_updatingForm = false;
			}
		}
	}
}
