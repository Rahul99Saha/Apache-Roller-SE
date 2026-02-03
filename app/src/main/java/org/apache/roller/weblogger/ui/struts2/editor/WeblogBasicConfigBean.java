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
 * Bean for basic weblog information configuration.
 * 
 * Extracted from WeblogConfigBean to improve modularization.
 * Contains: handle, name, tagline, about, icon, active status.
 */
public class WeblogBasicConfigBean {

    private String handle;
    private String name;
    private String tagline;
    private String about;
    private String icon;
    private boolean active = true;

    public String getHandle() {
        return handle;
    }

    public void setHandle(String handle) {
        this.handle = handle;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTagline() {
        return tagline;
    }

    public void setTagline(String tagline) {
        this.tagline = tagline;
    }

    public String getAbout() {
        return about;
    }

    public void setAbout(String about) {
        this.about = about;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public boolean getActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Copy values from a Weblog entity.
     */
    public void copyFrom(Weblog weblog) {
        this.handle = weblog.getHandle();
        this.name = weblog.getName();
        this.tagline = weblog.getTagline();
        this.about = weblog.getAbout();
        this.icon = weblog.getIconPath();
        this.active = weblog.getActive();
    }

    /**
     * Copy values to a Weblog entity.
     */
    public void copyTo(Weblog weblog) {
        weblog.setName(this.name);
        weblog.setTagline(this.tagline);
        weblog.setAbout(this.about);
        weblog.setIconPath(this.icon);
        weblog.setActive(this.active);
    }
}
