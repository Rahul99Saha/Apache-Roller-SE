/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.roller.weblogger.ui.struts2.editor;

import org.apache.roller.weblogger.pojos.Weblog;

/**
 * Bean for display-related weblog configuration.
 * 
 * Extracted from WeblogConfigBean to improve modularization.
 * Contains: locale, timezone, entry display count, language settings.
 */
public class WeblogDisplayConfigBean {

    private String locale;
    private String timeZone;
    private int entryDisplayCount = 15;
    private boolean enableMultiLang = false;
    private boolean showAllLangs = true;

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }

    public int getEntryDisplayCount() {
        return entryDisplayCount;
    }

    public void setEntryDisplayCount(int entryDisplayCount) {
        this.entryDisplayCount = entryDisplayCount;
    }

    public boolean isEnableMultiLang() {
        return enableMultiLang;
    }

    public void setEnableMultiLang(boolean enableMultiLang) {
        this.enableMultiLang = enableMultiLang;
    }

    public boolean isShowAllLangs() {
        return showAllLangs;
    }

    public void setShowAllLangs(boolean showAllLangs) {
        this.showAllLangs = showAllLangs;
    }

    /**
     * Copy values from a Weblog entity.
     */
    public void copyFrom(Weblog weblog) {
        this.locale = weblog.getLocale();
        this.timeZone = weblog.getTimeZone();
        this.entryDisplayCount = weblog.getEntryDisplayCount();
        this.enableMultiLang = weblog.isEnableMultiLang();
        this.showAllLangs = weblog.isShowAllLangs();
    }

    /**
     * Copy values to a Weblog entity.
     */
    public void copyTo(Weblog weblog) {
        weblog.setLocale(this.locale);
        weblog.setTimeZone(this.timeZone);
        weblog.setEntryDisplayCount(this.entryDisplayCount);
        weblog.setEnableMultiLang(this.enableMultiLang);
        weblog.setShowAllLangs(this.showAllLangs);
    }
}
