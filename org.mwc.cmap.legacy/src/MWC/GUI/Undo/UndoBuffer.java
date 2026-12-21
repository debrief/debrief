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

package MWC.GUI.Undo;

// Copyright MWC 1999, Debrief 3 Project

import java.util.Observable;
import java.util.Vector;

import MWC.GUI.Tools.Action;

public final class UndoBuffer extends Observable {
	static protected final int undo = 1;
	static protected final int redo = 2;
	private static final int UNSET = -1;
	private final Vector<Action> theActions;
	private int presentAction = UNSET;

	public UndoBuffer() {
		theActions = new Vector<Action>(0, 1);
	}

	/**
	 * add a new action to the buffer
	 */
	public void add(final Action newAction) {
		if (newAction != null)

			// see if it is worth adding, (is it undoable)
			if (newAction.isUndoable()) {

				theActions.addElement(newAction);
				presentAction = theActions.indexOf(newAction);
				bufferChanged();
			}
	}

	private void bufferChanged() {
		setChanged();
		notifyObservers();
	}

	public boolean canRedo() {
		return presentAction < theActions.size() - 1;
	}

	public boolean canUndo() {
		return presentAction >= 0;
	}

	/**
	 * close, and clear the buffer
	 *
	 */
	public void close() {
		// ok, empty it out!
		theActions.removeAllElements();
	}

	public boolean containsActions() {
		return !theActions.isEmpty();
	}

	/**
	 * get the name of the next operation
	 *
	 * @param source
	 * @param data
	 * @return
	 */
	public String getText(final Observable source, final int type) {
		String res = null;

		// find out whether this is undo or redo
		switch (type) {
		case undo:
			res = undoLabel();
			break;
		case redo:
			res = redoLabel();
			break;
		}

		return res;
	}

	/**
	 * redo the last operation 'undone'
	 */
	public void redo() {
		// check that we are not at the start of the list
		if (presentAction < theActions.size() - 1) {
			final Action act = theActions.elementAt(presentAction + 1);

			// check we have found it correctly
			if (act != null) {
				if (act.isRedoable()) {
					// do the undo
					act.execute();
					// and move left right
					presentAction += 1;

					bufferChanged();
				}
			}
		}
	}

	/**
	 * get a label describing the next thing which may be redone
	 *
	 * @return a String describing the next thing which may be redone
	 */
	public final String redoLabel() {
		final String res;
		if (canRedo()) {
			res = theActions.elementAt(presentAction + 1).toString();
		} else {
			res = "";
		}
		return res;
	}

	public void resetBuffer() {
		theActions.clear();
		presentAction = UNSET;
		bufferChanged();
	}

	/**
	 * do the next undo we need
	 */
	public void undo() {

		// check that we have some actions at all
		if (theActions.size() == 0)
			return;

		// check that we are not at the start of the list
		if (presentAction >= 0) {
			final Action act = theActions.elementAt(presentAction);

			// check we have found it correctly
			if (act != null) {

				if (act.isUndoable()) {
					// do the undo
					act.undo();
					// and move left one
					presentAction -= 1;

					bufferChanged();
				}
			}
		}
	}

	/**
	 * get a label describing the next thing which may be undone
	 *
	 * @return a String describing the next thing which may be undone
	 */
	public final String undoLabel() {
		final String res;
		if (canUndo()) {
			res = theActions.elementAt(presentAction).toString();
		} else {
			res = "";
		}
		return res;
	}

}
