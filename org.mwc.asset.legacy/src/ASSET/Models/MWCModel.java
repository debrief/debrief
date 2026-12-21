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

package ASSET.Models;

/**
 * Created by IntelliJ IDEA. User: Ian.Mayo Date: May 16, 2003 Time: 1:50:13 PM
 * Interface implemented by an algorithm modelling a real-world system.
 */
public interface MWCModel {
	/**
	 * get the version details for this model.
	 */
	public String getVersion();

}
