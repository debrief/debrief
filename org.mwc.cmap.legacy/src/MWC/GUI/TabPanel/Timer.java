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

package MWC.GUI.TabPanel;

import java.awt.AWTEventMulticaster;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeListener;
import java.beans.PropertyVetoException;
import java.beans.VetoableChangeListener;

//	05/30/97	LAB	Updated to support Java 1.1
//	06/06/97	LAB	Removed deprecated (unusable in 1.1) functions:
//					public void setEventType(int type)
//					public int getEventType()
//					public void setTarget(Component t)
//					public Component getTarget()
//	06/24/97	LAB	Changed the behavior of the start and stop
//					methods to actually start and stop the thread
//					instead of suspending and resuming it.  Added
//					pause() and resume() for this purpose.
//  07/23/97    CAR implemented readObject
//	08/19/97	LAB	Fixed a bug where Timer would keep going even if repeat was set to false.
//					Fixed resume to only resume if currently paused.  Changed property
//					names used by firePropertyChange to follow the naming conventions set
//					forth in the Bean Spec. (lowwer case first letter, unless second letter
//					is capitalized too).  Made package level data protected.

/**
 *
 * Sets a timer to wait before an action event is posted to a component. The
 * caller can specify the target component, the event to send to the component,
 * and the time delay.
 *
 * The timer is implemented as a thread. The one of the start(...) methods
 * should be called to start the thread.
 *
 *
 * @version 1.0, Nov 26, 1996
 *
 * @author Symantec
 *
 */
public class Timer implements Runnable, java.io.Serializable {
	/**
	 *
	 */
	private static final long serialVersionUID = 1L;

	protected Component target;

	protected int eventType;

	protected boolean repeat;

	protected boolean repeating;

	protected boolean execute;

	protected boolean live;

	protected int delay;

	protected String actionCommand;

	protected ActionListener actionListener = null;

	transient protected Thread thread;

	/**
	 * Parks and wakes the timer thread. Java 23 removed Thread.suspend() and
	 * resume(), which this class used: {@link #park()} and {@link #unpark()}
	 * keep their behaviour, so a wake-up is lost if the thread isn't parked.
	 */
	private transient Object monitor = new Object();

	private transient boolean parked;

	private transient boolean released;

	private final VetoableChangeSupport vetos = new VetoableChangeSupport(this);

	private final PropertyChangeSupport changes = new PropertyChangeSupport(this);

	/**
	 * Creates a timer with the default delay. After 1000 miliseconds this timer
	 * will fire an ActionEvent. It will not repeat.
	 */
	public Timer() {
		this(1000, false);
	}

	/**
	 * Creates a timer with specified repeat setting and the default delay. After
	 * 1000 miliseconds this timer will fire an ActionEvent. It may repeat,
	 * depending on r.
	 *
	 * @param r if true, reset and repeat after generating the event
	 */
	public Timer(final boolean r) {
		this(1000, r);
	}

	/**
	 * @deprecated
	 * @see symantec.itools.util.Timer#Timer(int, boolean)
	 */
	@Deprecated
	public Timer(final Component t) {
		this(1000);
	}

	/**
	 * @deprecated
	 * @see symantec.itools.util.Timer#Timer(int, boolean)
	 */
	@Deprecated
	public Timer(final Component t, final int d) {
		this(d, false);
	}

	/**
	 * @deprecated
	 * @see symantec.itools.util.Timer#Timer(int, boolean)
	 */
	@Deprecated
	public Timer(final Component t, final int d, final boolean r) {
		this(d, r);
	}

	/**
	 * @deprecated
	 * @see symantec.itools.util.Timer#Timer(int, boolean)
	 */
	@Deprecated
	public Timer(final Component t, final int d, final boolean r, final int e) {
		this(d, r);
	}

	/**
	 * Creates a timer with specified delay. After the specified delay this timer
	 * will fire an ActionEvent. It will not repeat.
	 *
	 * @param d the delay in milliseconds
	 */
	public Timer(final int d) {
		this(d, false);
	}

	/**
	 * Creates a timer with specified delay and repeat setting. After the specified
	 * delay this timer will fire an ActionEvent. It may repeat, depending on r.
	 *
	 * @param d the delay in milliseconds
	 * @param r if true, reset and repeat after generating the event
	 */
	public Timer(final int d, final boolean r) {
		delay = d;
		repeat = r;
		execute = false;
		thread = new Thread(this);
	}

	/**
	 * Adds the specified action listener to receive action events from this button.
	 *
	 * @param l the action listener
	 */
	public void addActionListener(final ActionListener l) {
		actionListener = AWTEventMulticaster.add(actionListener, l);
	}

	/**
	 * Adds a listener for all property change events.
	 *
	 * @param listener the listener to add
	 * @see #removePropertyChangeListener
	 */
	public void addPropertyChangeListener(final PropertyChangeListener listener) {
		changes.addPropertyChangeListener(listener);
	}

	/**
	 * Adds a listener for all vetoable property change events.
	 *
	 * @param listener the listener to add
	 * @see #removeVetoableChangeListener
	 */
	public void addVetoableChangeListener(final VetoableChangeListener listener) {
		vetos.addVetoableChangeListener(listener);
	}

	/**
	 * Returns the command name of the action event fired by this button.
	 *
	 * @see #setActionCommand
	 */
	public String getActionCommand() {
		return actionCommand;
	}

	/**
	 * Obtains the delay time setting for this timer.
	 *
	 * @return the current delay setting for this timer, in milliseconds
	 * @see #setDelay(int)
	 */
	public int getDelay() {
		return delay;
	}

	/**
	 * @deprecated
	 * @see #isRepeat()
	 */
	@Deprecated
	public boolean getRepeat() {
		return isRepeat();
	}

	/**
	 * Obtains the repeat setting of the timer.
	 *
	 * @return true if this timer is set to repeat, false if this timer does not
	 *         repeat
	 * @see #setRepeat
	 */
	public boolean isRepeat() {
		return repeat;
	}

	/**
	 * Pauses the timer. Differs from stop in that the timer is continued from
	 * whatever state it was in before pausing.
	 * <p>
	 * start() and stop() overrule this function.
	 *
	 * @see #resume
	 * @see #start
	 * @see #stop
	 */
	public void pause() {
		execute = false;
	}

	private void readObject(final java.io.ObjectInputStream in) throws java.io.IOException, ClassNotFoundException {
		in.defaultReadObject();

		execute = false;
		monitor = new Object();
		thread = new Thread(this);
	}

	/**
	 * Blocks the timer thread until {@link #unpark()} is called.
	 *
	 * @throws InterruptedException if the thread is interrupted while parked
	 */
	private void park() throws InterruptedException {
		synchronized (monitor) {
			parked = true;
			released = false;
			try {
				while (!released) {
					monitor.wait();
				}
			} finally {
				parked = false;
			}
		}
	}

	/**
	 * Wakes the timer thread if it is parked; otherwise does nothing.
	 */
	private void unpark() {
		synchronized (monitor) {
			if (parked) {
				released = true;
				monitor.notifyAll();
			}
		}
	}

	/**
	 * Removes the specified action listener so it no longer receives action events
	 * from this button.
	 *
	 * @param l the action listener
	 */
	public void removeActionListener(final ActionListener l) {
		actionListener = AWTEventMulticaster.remove(actionListener, l);
	}

	/**
	 * Removes a listener for all property change events.
	 *
	 * @param listener the listener to remove
	 * @see #addPropertyChangeListener
	 */
	public void removePropertyChangeListener(final PropertyChangeListener listener) {
		changes.removePropertyChangeListener(listener);
	}

	/**
	 * Removes a listener for all vetoable property change events.
	 *
	 * @param listener the listener to remove
	 * @see #addVetoableChangeListener
	 */
	public void removeVetoableChangeListener(final VetoableChangeListener listener) {
		vetos.removeVetoableChangeListener(listener);
	}

	/**
	 * Resumes the timer. Differs from start in that the timer is continued from
	 * whatever state it was in before pausing.
	 * <p>
	 * start() and stop() overrule this function
	 *
	 * @see #pause
	 * @see #start
	 * @see #stop
	 */
	public void resume() {
		if (execute != true) {
			execute = true;
			unpark();
		}
	}

	/**
	 * The thread body. This method is called by the Java virtual machine in
	 * response to a start call by the user.
	 *
	 * @see #start()
	 * @see #start(int)
	 * @see #start(boolean)
	 * @see #start(int, boolean)
	 * @see #stop
	 */
	@Override
	public void run() {
		try {
			if (!execute)
				park();
			while (live) {
				do {
					repeating = repeat;
					Thread.sleep(delay);
					if (execute) {
						sourceActionEvent();
					}
				} while (repeating && live);

				if ((!execute && live) || !repeating)
					park();
			}
		} catch (final InterruptedException e) {
			// stopped: the thread ends
		}
	}

	/**
	 * Sets the command name of the action event fired by this button.
	 *
	 * @param command Tthe name of the action event command fired by this button
	 * @see #getActionCommand
	 * @exception PropertyVetoException if the specified property value is
	 *                                  unacceptable
	 */
	public void setActionCommand(final String command) throws PropertyVetoException {
		final String oldValue = actionCommand;

		vetos.fireVetoableChange("actionCommand", oldValue, command);
		actionCommand = command;
		changes.firePropertyChange("actionCommand", oldValue, command);
	}

	/**
	 * Sets the delay time for this timer.
	 *
	 * @param d the delay in milliseconds. This delay will be used starting after
	 *          the current delay elapses
	 *
	 * @exception PropertyVetoException if the specified property value is
	 *                                  unacceptable
	 * @see #getDelay()
	 */
	public void setDelay(final int d) throws PropertyVetoException {
		final Integer newValue = new Integer(d);
		final Integer oldValue = new Integer(delay);

		vetos.fireVetoableChange("delay", oldValue, newValue);

		delay = d;

		changes.firePropertyChange("delay", oldValue, newValue);
	}

	/**
	 * Changes the repeat setting of the timer. If the repeat setting is false a
	 * single event will be generated. When set to true the timer produces a series
	 * of events.
	 *
	 * @param f reset and repeat after generating the event
	 * @exception PropertyVetoException if the specified property value is
	 *                                  unacceptable
	 * @see #isRepeat
	 */
	public void setRepeat(final boolean f) throws PropertyVetoException {
		final Boolean newValue = new Boolean(f);
		final Boolean oldValue = new Boolean(repeat);

		vetos.fireVetoableChange("repeat", oldValue, newValue);

		repeat = f;

		changes.firePropertyChange("repeat", oldValue, newValue);
	}

	/**
	 * Fires an action event to the listeners.
	 *
	 * @see #setActionCommand
	 */
	public void sourceActionEvent() {
		if (actionListener != null)
			actionListener.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, actionCommand));
	}

	/**
	 * Starts the timer with existing settings.
	 *
	 * @see #start(int)
	 * @see #start(boolean)
	 * @see #start(int, boolean)
	 * @see #stop
	 * @see #run
	 */
	public void start() {
		execute = true;
		live = true;
		if (thread.isAlive()) {
			unpark();
		} else {
			thread = new Thread(this);
			thread.start();
		}
	}

	/**
	 * Starts the timer using the specified repeat setting.
	 *
	 * @param r reset and repeat after generating the event
	 * @exception PropertyVetoException if the specified property value is
	 *                                  unacceptable
	 * @see #start()
	 * @see #start(int)
	 * @see #start(int, boolean)
	 * @see #stop
	 * @see #run
	 */
	public void start(final boolean r) throws PropertyVetoException {
		setRepeat(r);

		start();
	}

	/**
	 * Starts the timer using the specified delay.
	 *
	 * @param d the delay in milliseconds
	 * @exception PropertyVetoException if the specified property value is
	 *                                  unacceptable
	 * @see #start()
	 * @see #start(boolean)
	 * @see #start(int, boolean)
	 * @see #stop
	 * @see #run
	 */
	public void start(final int d) throws PropertyVetoException {
		setDelay(d);

		start();
	}

	/**
	 * Starts the timer using the specified delay and repeat settings.
	 *
	 * @param d the delay in milliseconds
	 * @param r reset and repeat after generating the event
	 * @exception PropertyVetoException if the specified property value is
	 *                                  unacceptable
	 * @see #start()
	 * @see #start(int)
	 * @see #start(boolean)
	 * @see #stop
	 * @see #run
	 */
	public void start(final int d, final boolean r) throws PropertyVetoException {
		setDelay(d);
		setRepeat(r);

		start();
	}

	/**
	 * Stops the timer. After return the timer will generate no more events.
	 *
	 * @see #start
	 */
	public void stop() {
		execute = false;
		repeating = false;
		live = false;
		unpark();
	}
}
