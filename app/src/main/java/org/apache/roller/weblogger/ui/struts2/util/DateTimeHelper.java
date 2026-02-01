/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  The ASF licenses this file to You
 * under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.  For additional information regarding
 * copyright in this work, please see the NOTICE file in the top level
 * directory of this distribution.
 */

package org.apache.roller.weblogger.ui.struts2.util;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Helper class for date, time, and locale related utilities.
 * Encapsulates all date/time formatting and locale list generation logic.
 */
public class DateTimeHelper {
    
    private final Locale currentLocale;
    
    public DateTimeHelper(Locale locale) {
        this.currentLocale = locale;
    }
    
    /**
     * Get the short date format pattern for the current locale.
     */
    public String getShortDateFormat() {
        DateFormat sdf = DateFormat.getDateInstance(DateFormat.SHORT, currentLocale);
        if (sdf instanceof SimpleDateFormat) {
            return ((SimpleDateFormat)sdf).toPattern();
        }
        return "yyyy/MM/dd";
    }
    
    /**
     * Get the medium date format pattern for the current locale.
     */
    public String getMediumDateFormat() {
        DateFormat sdf = DateFormat.getDateInstance(DateFormat.MEDIUM, currentLocale);
        if (sdf instanceof SimpleDateFormat) {
            return ((SimpleDateFormat)sdf).toPattern();
        }
        return "MMM dd, yyyy";
    }
    
    /**
     * Get list of available locales.
     */
    public List<Locale> getLocalesList() {
        return UIUtils.getLocales();
    }
    
    /**
     * Get list of available time zones.
     */
    public List<String> getTimeZonesList() {
        return UIUtils.getTimeZones();
    }
    
    /**
     * Get list of hours (0-23).
     */
    public List<Integer> getHoursList() {
        return IntStream.range(0, 24).boxed().collect(Collectors.toList());
    }
    
    /**
     * Get list of minutes (0-59).
     */
    public List<Integer> getMinutesList() {
        return IntStream.range(0, 60).boxed().collect(Collectors.toList());
    }
    
    /**
     * Get list of seconds (0-59).
     */
    public List<Integer> getSecondsList() {
        return getMinutesList();
    }
}
