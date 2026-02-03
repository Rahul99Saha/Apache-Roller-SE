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

package org.apache.roller.weblogger.business;

import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.business.plugins.PluginManager;
import org.apache.roller.weblogger.business.plugins.entry.WeblogEntryPlugin;
import org.apache.roller.weblogger.business.themes.ThemeManager;
import org.apache.roller.weblogger.pojos.CommentSearchCriteria;
import org.apache.roller.weblogger.pojos.GlobalPermission;
import org.apache.roller.weblogger.pojos.TagStat;
import org.apache.roller.weblogger.pojos.User;
import org.apache.roller.weblogger.pojos.Weblog;
import org.apache.roller.weblogger.pojos.WeblogBookmarkFolder;
import org.apache.roller.weblogger.pojos.WeblogCategory;
import org.apache.roller.weblogger.pojos.WeblogEntry;
import org.apache.roller.weblogger.pojos.WeblogEntry.PubStatus;
import org.apache.roller.weblogger.pojos.WeblogEntryComment;
import org.apache.roller.weblogger.pojos.WeblogEntrySearchCriteria;
import org.apache.roller.weblogger.pojos.WeblogHitCount;
import org.apache.roller.weblogger.pojos.WeblogPermission;
import org.apache.roller.weblogger.pojos.WeblogTheme;

/**
 * Service class for weblog-related queries.
 * 
 * This class extracts query logic from Weblog.java and WeblogEntry.java
 * to break cyclic dependencies between POJOs and business layer.
 * Instead of POJOs accessing business managers directly,
 * this service provides a clean separation of concerns.
 * 
 * Usage:
 * WeblogQueryService queryService =
 * WebloggerFactory.getWeblogger().getWeblogQueryService();
 * List<WeblogEntry> entries = queryService.getRecentWeblogEntries(weblog, null,
 * 10);
 * 
 * @see Weblog
 * @see WeblogEntry
 */
public class WeblogQueryService {

    private static final Log log = LogFactory.getLog(WeblogQueryService.class);
    private static final int MAX_ENTRIES = 100;

    private final WeblogEntryManager weblogEntryManager;
    private final BookmarkManager bookmarkManager;
    private final UserManager userManager;
    private final ThemeManager themeManager;
    private final PluginManager pluginManager;
    private final URLStrategy urlStrategy;

    /**
     * Constructor with dependency injection.
     */
    public WeblogQueryService(WeblogEntryManager weblogEntryManager, BookmarkManager bookmarkManager) {
        this.weblogEntryManager = weblogEntryManager;
        this.bookmarkManager = bookmarkManager;
        // These will be injected via Weblogger - null-safe access through getters
        this.userManager = null;
        this.themeManager = null;
        this.pluginManager = null;
        this.urlStrategy = null;
    }

    /**
     * Full constructor with all dependencies.
     */
    public WeblogQueryService(WeblogEntryManager weblogEntryManager, 
                              BookmarkManager bookmarkManager,
                              UserManager userManager,
                              ThemeManager themeManager,
                              PluginManager pluginManager,
                              URLStrategy urlStrategy) {
        this.weblogEntryManager = weblogEntryManager;
        this.bookmarkManager = bookmarkManager;
        this.userManager = userManager;
        this.themeManager = themeManager;
        this.pluginManager = pluginManager;
        this.urlStrategy = urlStrategy;
    }

    // ========================================================================
    // New methods to break cyclic dependencies (moved from Weblog.java)
    // ========================================================================

    /**
     * Get the Theme object in use by a weblog.
     * 
     * @param weblog The weblog to get theme for
     * @return WeblogTheme The theme for the weblog, or null if error
     */
    public WeblogTheme getTheme(Weblog weblog) {
        try {
            if (themeManager != null) {
                return themeManager.getTheme(weblog);
            }
            // Fallback to WebloggerFactory if not injected
            return WebloggerFactory.getWeblogger().getThemeManager().getTheme(weblog);
        } catch (WebloggerException ex) {
            log.error("Error getting theme for weblog - " + weblog.getHandle(), ex);
        }
        return null;
    }

    /**
     * Get the creator User object for a weblog.
     * 
     * @param weblog The weblog to get creator for
     * @return User The creator user, or null if not found
     */
    public User getCreator(Weblog weblog) {
        try {
            UserManager umgr = getUserManager();
            return umgr.getUserByUserName(weblog.getCreatorUserName());
        } catch (Exception e) {
            log.error("ERROR fetching user object for username: " + weblog.getCreatorUserName(), e);
        }
        return null;
    }

    /**
     * Get the creator User object for a weblog entry.
     * 
     * @param entry The weblog entry to get creator for
     * @return User The creator user, or null if not found
     */
    public User getCreator(WeblogEntry entry) {
        try {
            UserManager umgr = getUserManager();
            return umgr.getUserByUserName(entry.getCreatorUserName());
        } catch (Exception e) {
            log.error("ERROR fetching user object for username: " + entry.getCreatorUserName(), e);
        }
        return null;
    }

    /**
     * Check if user has specified permission actions in a weblog.
     * 
     * @param weblog  The weblog to check permissions for
     * @param user    The user to check
     * @param actions List of permission actions to check
     * @return true if user has all specified permissions
     */
    public boolean hasUserPermissions(Weblog weblog, User user, List<String> actions) {
        try {
            UserManager umgr = getUserManager();
            WeblogPermission userPerms = new WeblogPermission(weblog, user, actions);
            return umgr.checkPermission(userPerms, user);
        } catch (WebloggerException ex) {
            log.error("ERROR checking user permission", ex);
        }
        return false;
    }

    /**
     * Get the URL for a weblog (relative).
     * 
     * @param weblog The weblog to get URL for
     * @return The weblog URL
     */
    public String getWeblogURL(Weblog weblog) {
        return getUrlStrategy().getWeblogURL(weblog, null, false);
    }

    /**
     * Get the absolute URL for a weblog.
     * 
     * @param weblog The weblog to get URL for
     * @return The absolute weblog URL
     */
    public String getWeblogAbsoluteURL(Weblog weblog) {
        return getUrlStrategy().getWeblogURL(weblog, null, true);
    }

    /**
     * Get initialized plugins for a weblog.
     * 
     * @param weblog The weblog to get plugins for
     * @return Map of initialized plugins
     */
    public Map<String, WeblogEntryPlugin> getInitializedPlugins(Weblog weblog) {
        try {
            PluginManager ppmgr = getPluginManager();
            return ppmgr.getWeblogEntryPlugins(weblog);
        } catch (Exception e) {
            log.error("ERROR: initializing plugins");
        }
        return null;
    }

    /**
     * Get comments for a weblog entry.
     * 
     * @param entry        The entry to get comments for
     * @param approvedOnly Whether to return only approved comments
     * @return List of comments
     */
    public List<WeblogEntryComment> getEntryComments(WeblogEntry entry, boolean approvedOnly) {
        try {
            CommentSearchCriteria csc = new CommentSearchCriteria();
            csc.setWeblog(entry.getWebsite());
            csc.setEntry(entry);
            csc.setStatus(approvedOnly ? WeblogEntryComment.ApprovalStatus.APPROVED : null);
            return weblogEntryManager.getComments(csc);
        } catch (WebloggerException e) {
            log.error("ERROR getting comments for entry", e);
        }
        return Collections.emptyList();
    }

    /**
     * Check if user has write permissions for a weblog entry.
     * 
     * @param entry The entry to check permissions for
     * @param user  The user to check
     * @return true if user can write to this entry
     */
    public boolean hasWritePermissions(WeblogEntry entry, User user) {
        try {
            UserManager umgr = getUserManager();
            
            // global admins can hack whatever they want
            GlobalPermission adminPerm = 
                new GlobalPermission(Collections.singletonList(GlobalPermission.ADMIN));
            if (umgr.checkPermission(adminPerm, user)) {
                return true;
            }
            
            WeblogPermission perm = umgr.getWeblogPermission(entry.getWebsite(), user);
            if (perm == null) {
                return false;
            }
            
            boolean author = perm.hasAction(WeblogPermission.POST) || perm.hasAction(WeblogPermission.ADMIN);
            boolean limited = !author && perm.hasAction(WeblogPermission.EDIT_DRAFT);
            
            return author || (limited && (entry.getStatus() == PubStatus.DRAFT || 
                                          entry.getStatus() == PubStatus.PENDING));
        } catch (WebloggerException ex) {
            log.error("ERROR checking write permissions", ex);
        }
        return false;
    }

    /**
     * Get permalink for a weblog entry.
     * 
     * @param entry The entry to get permalink for
     * @return The absolute permalink URL
     */
    public String getPermalink(WeblogEntry entry) {
        return getUrlStrategy().getWeblogEntryURL(entry.getWebsite(), null, entry.getAnchor(), true);
    }

    // Helper methods for lazy access to managers
    private UserManager getUserManager() {
        if (userManager != null) {
            return userManager;
        }
        return WebloggerFactory.getWeblogger().getUserManager();
    }

    private URLStrategy getUrlStrategy() {
        if (urlStrategy != null) {
            return urlStrategy;
        }
        return WebloggerFactory.getWeblogger().getUrlStrategy();
    }

    private PluginManager getPluginManager() {
        if (pluginManager != null) {
            return pluginManager;
        }
        return WebloggerFactory.getWeblogger().getPluginManager();
    }

    // ========================================================================
    // Original methods (existing functionality)
    // ========================================================================

    /**
     * Get weblog entry by anchor.
     * 
     * @param weblog The weblog to search in
     * @param anchor The anchor string of the entry
     * @return The WeblogEntry or null if not found
     */
    public WeblogEntry getWeblogEntry(Weblog weblog, String anchor) {
        try {
            return weblogEntryManager.getWeblogEntryByAnchor(weblog, anchor);
        } catch (WebloggerException e) {
            log.error("ERROR: getting entry by anchor", e);
        }
        return null;
    }

    /**
     * Get weblog category by name.
     * 
     * @param weblog       The weblog to search in
     * @param categoryName The category name (or null for first category)
     * @return The WeblogCategory or null if not found
     */
    public WeblogCategory getWeblogCategory(Weblog weblog, String categoryName) {
        try {
            if (categoryName != null && !"nil".equals(categoryName)) {
                return weblogEntryManager.getWeblogCategoryByName(weblog, categoryName);
            } else {
                return weblog.getWeblogCategories().iterator().next();
            }
        } catch (WebloggerException e) {
            log.error("ERROR: fetching category: " + categoryName, e);
        }
        return null;
    }

    /**
     * Get up to 100 most recent published entries in weblog.
     * 
     * @param weblog The weblog to get entries from
     * @param cat    Category name or null for no category restriction
     * @param length Max entries to return (1-100)
     * @return List of weblog entry objects
     */
    public List<WeblogEntry> getRecentWeblogEntries(Weblog weblog, String cat, int length) {
        if (cat != null && "nil".equals(cat)) {
            cat = null;
        }
        if (length > MAX_ENTRIES) {
            length = MAX_ENTRIES;
        }
        if (length < 1) {
            return Collections.emptyList();
        }
        try {
            WeblogEntrySearchCriteria wesc = new WeblogEntrySearchCriteria();
            wesc.setWeblog(weblog);
            wesc.setCatName(cat);
            wesc.setStatus(PubStatus.PUBLISHED);
            wesc.setMaxResults(length);
            return weblogEntryManager.getWeblogEntries(wesc);
        } catch (WebloggerException e) {
            log.error("ERROR: getting recent entries", e);
        }
        return Collections.emptyList();
    }

    /**
     * Get up to 100 most recent published entries by tag.
     * 
     * @param weblog The weblog to get entries from
     * @param tag    Blog entry tag to query by
     * @param length Max entries to return (1-100)
     * @return List of weblog entry objects
     */
    public List<WeblogEntry> getRecentWeblogEntriesByTag(Weblog weblog, String tag, int length) {
        if (tag != null && "nil".equals(tag)) {
            tag = null;
        }
        if (length > MAX_ENTRIES) {
            length = MAX_ENTRIES;
        }
        if (length < 1) {
            return Collections.emptyList();
        }
        List<String> tags = Collections.emptyList();
        if (tag != null) {
            tags = List.of(tag);
        }
        try {
            WeblogEntrySearchCriteria wesc = new WeblogEntrySearchCriteria();
            wesc.setWeblog(weblog);
            wesc.setTags(tags);
            wesc.setStatus(PubStatus.PUBLISHED);
            wesc.setMaxResults(length);
            return weblogEntryManager.getWeblogEntries(wesc);
        } catch (WebloggerException e) {
            log.error("ERROR: getting recent entries by tag", e);
        }
        return Collections.emptyList();
    }

    /**
     * Get up to 100 most recent approved and non-spam comments.
     * 
     * @param weblog The weblog to get comments from
     * @param length Max entries to return (1-100)
     * @return List of comment objects
     */
    public List<WeblogEntryComment> getRecentComments(Weblog weblog, int length) {
        if (length > MAX_ENTRIES) {
            length = MAX_ENTRIES;
        }
        if (length < 1) {
            return Collections.emptyList();
        }
        try {
            CommentSearchCriteria csc = new CommentSearchCriteria();
            csc.setWeblog(weblog);
            csc.setStatus(WeblogEntryComment.ApprovalStatus.APPROVED);
            csc.setReverseChrono(true);
            csc.setMaxResults(length);
            return weblogEntryManager.getComments(csc);
        } catch (WebloggerException e) {
            log.error("ERROR: getting recent comments", e);
        }
        return Collections.emptyList();
    }

    /**
     * Get bookmark folder by name.
     * 
     * @param weblog     The weblog to get folder from
     * @param folderName Name of folder (null or "/" for default folder)
     * @return The folder or null if not found
     */
    public WeblogBookmarkFolder getBookmarkFolder(Weblog weblog, String folderName) {
        try {
            if (folderName == null || "nil".equals(folderName) || "/".equals(folderName.trim())) {
                return bookmarkManager.getDefaultFolder(weblog);
            } else {
                return bookmarkManager.getFolder(weblog, folderName);
            }
        } catch (WebloggerException e) {
            log.error("ERROR: fetching folder for weblog", e);
        }
        return null;
    }

    /**
     * Get number of hits counted today.
     * 
     * @param weblog The weblog to get hits for
     * @return Today's hit count
     */
    public int getTodaysHits(Weblog weblog) {
        try {
            WeblogHitCount hitCount = weblogEntryManager.getHitCountByWeblog(weblog);
            return (hitCount != null) ? hitCount.getDailyHits() : 0;
        } catch (WebloggerException e) {
            log.error("Error getting weblog hit count", e);
        }
        return 0;
    }

    /**
     * Get popular tags for a weblog.
     * 
     * @param weblog    The weblog to get tags for
     * @param sinceDays Number of days into past (or -1 for all days)
     * @param length    Max number of tags to return
     * @return List of TagStat objects
     */
    public List<TagStat> getPopularTags(Weblog weblog, int sinceDays, int length) {
        Date startDate = null;
        if (sinceDays > 0) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(new Date());
            cal.add(Calendar.DATE, -1 * sinceDays);
            startDate = cal.getTime();
        }
        try {
            return weblogEntryManager.getPopularTags(weblog, startDate, 0, length);
        } catch (Exception e) {
            log.error("ERROR: fetching popular tags for weblog " + weblog.getName(), e);
        }
        return Collections.emptyList();
    }

    /**
     * Get total comment count for a weblog.
     * 
     * @param weblog The weblog to count comments for
     * @return Comment count
     */
    public long getCommentCount(Weblog weblog) {
        try {
            return weblogEntryManager.getCommentCount(weblog);
        } catch (WebloggerException e) {
            log.error("Error getting comment count for weblog " + weblog.getName(), e);
        }
        return 0;
    }

    /**
     * Get total entry count for a weblog.
     * 
     * @param weblog The weblog to count entries for
     * @return Entry count
     */
    public long getEntryCount(Weblog weblog) {
        try {
            return weblogEntryManager.getEntryCount(weblog);
        } catch (WebloggerException e) {
            log.error("Error getting entry count for weblog " + weblog.getName(), e);
        }
        return 0;
    }
}
