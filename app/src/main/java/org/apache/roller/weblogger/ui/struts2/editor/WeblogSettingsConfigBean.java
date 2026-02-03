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

import org.apache.commons.lang3.StringUtils;
import org.apache.roller.weblogger.pojos.Weblog;

/**
 * Bean for advanced weblog settings configuration.
 * 
 * Extracted from WeblogConfigBean to improve modularization.
 * Contains: editor, plugins, API, analytics settings.
 */
public class WeblogSettingsConfigBean {

    private String editorPage;
    private boolean enableBloggerApi = false;
    private String bloggerCategoryId;
    private String[] defaultPluginsArray;
    private String analyticsCode;

    public String getEditorPage() {
        return editorPage;
    }

    public void setEditorPage(String editorPage) {
        this.editorPage = editorPage;
    }

    public boolean getEnableBloggerApi() {
        return enableBloggerApi;
    }

    public void setEnableBloggerApi(boolean enableBloggerApi) {
        this.enableBloggerApi = enableBloggerApi;
    }

    public String getBloggerCategoryId() {
        return bloggerCategoryId;
    }

    public void setBloggerCategoryId(String bloggerCategoryId) {
        this.bloggerCategoryId = bloggerCategoryId;
    }

    public String[] getDefaultPluginsArray() {
        return defaultPluginsArray;
    }

    public void setDefaultPluginsArray(String[] defaultPluginsArray) {
        this.defaultPluginsArray = defaultPluginsArray;
    }

    public String getAnalyticsCode() {
        return analyticsCode;
    }

    public void setAnalyticsCode(String analyticsCode) {
        this.analyticsCode = analyticsCode;
    }

    /**
     * Copy values from a Weblog entity.
     */
    public void copyFrom(Weblog weblog) {
        this.editorPage = weblog.getEditorPage();
        this.enableBloggerApi = weblog.getEnableBloggerApi();
        if (weblog.getBloggerCategory() != null) {
            this.bloggerCategoryId = weblog.getBloggerCategory().getId();
        }
        if (weblog.getDefaultPlugins() != null) {
            this.defaultPluginsArray = StringUtils.split(weblog.getDefaultPlugins(), ",");
        }
        this.analyticsCode = weblog.getAnalyticsCode();
    }

    /**
     * Copy values to a Weblog entity.
     */
    public void copyTo(Weblog weblog) {
        weblog.setEditorPage(this.editorPage);
        weblog.setEnableBloggerApi(this.enableBloggerApi);
        weblog.setDefaultPlugins(StringUtils.join(this.defaultPluginsArray, ","));
        weblog.setAnalyticsCode(this.analyticsCode);
    }
}
