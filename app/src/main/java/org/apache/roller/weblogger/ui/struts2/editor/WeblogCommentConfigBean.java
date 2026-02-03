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
 * Bean for comment-related weblog configuration.
 * 
 * Extracted from WeblogConfigBean to improve modularization.
 * Contains: comment settings, moderation, email notifications.
 */
public class WeblogCommentConfigBean {

    private boolean allowComments = false;
    private boolean defaultAllowComments = false;
    private String defaultCommentDays = "0";
    private boolean moderateComments = false;
    private boolean emailComments = false;
    private String emailAddress;
    private boolean commentModerationRequired = false;
    private String bannedwordslist;
    private boolean applyCommentDefaults = false;

    public boolean getAllowComments() {
        return allowComments;
    }

    public void setAllowComments(boolean allowComments) {
        this.allowComments = allowComments;
    }

    public boolean getDefaultAllowComments() {
        return defaultAllowComments;
    }

    public void setDefaultAllowComments(boolean defaultAllowComments) {
        this.defaultAllowComments = defaultAllowComments;
    }

    public String getDefaultCommentDays() {
        return defaultCommentDays;
    }

    public void setDefaultCommentDays(String defaultCommentDays) {
        this.defaultCommentDays = defaultCommentDays;
    }

    public boolean getModerateComments() {
        return moderateComments;
    }

    public void setModerateComments(boolean moderateComments) {
        this.moderateComments = moderateComments;
    }

    public boolean getEmailComments() {
        return emailComments;
    }

    public void setEmailComments(boolean emailComments) {
        this.emailComments = emailComments;
    }

    public String getEmailAddress() {
        return emailAddress;
    }

    public void setEmailAddress(String emailAddress) {
        this.emailAddress = emailAddress;
    }

    public boolean getCommentModerationRequired() {
        return commentModerationRequired;
    }

    public void setCommentModerationRequired(boolean commentModerationRequired) {
        this.commentModerationRequired = commentModerationRequired;
    }

    public String getBannedwordslist() {
        return bannedwordslist;
    }

    public void setBannedwordslist(String bannedwordslist) {
        this.bannedwordslist = bannedwordslist;
    }

    public boolean getApplyCommentDefaults() {
        return applyCommentDefaults;
    }

    public void setApplyCommentDefaults(boolean applyCommentDefaults) {
        this.applyCommentDefaults = applyCommentDefaults;
    }

    /**
     * Copy values from a Weblog entity.
     */
    public void copyFrom(Weblog weblog) {
        this.allowComments = weblog.getAllowComments();
        this.defaultAllowComments = weblog.getDefaultAllowComments();
        this.defaultCommentDays = String.valueOf(weblog.getDefaultCommentDays());
        this.moderateComments = weblog.getModerateComments();
        this.emailComments = weblog.getEmailComments();
        this.emailAddress = weblog.getEmailAddress();
        this.commentModerationRequired = weblog.getCommentModerationRequired();
        this.bannedwordslist = weblog.getBannedwordslist();
    }

    /**
     * Copy values to a Weblog entity.
     */
    public void copyTo(Weblog weblog) {
        weblog.setAllowComments(this.allowComments);
        weblog.setDefaultAllowComments(this.defaultAllowComments);
        weblog.setDefaultCommentDays(Integer.parseInt(this.defaultCommentDays));
        weblog.setModerateComments(this.moderateComments);
        weblog.setEmailComments(this.emailComments);
        weblog.setEmailAddress(this.emailAddress);
        weblog.setCommentModerationRequired(this.commentModerationRequired);
        weblog.setBannedwordslist(this.bannedwordslist);
    }
}
