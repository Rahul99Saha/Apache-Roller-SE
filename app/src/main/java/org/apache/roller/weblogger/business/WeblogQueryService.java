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

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.roller.weblogger.WebloggerException;
import org.apache.roller.weblogger.pojos.CommentSearchCriteria;
import org.apache.roller.weblogger.pojos.TagStat;
import org.apache.roller.weblogger.pojos.Weblog;
import org.apache.roller.weblogger.pojos.WeblogBookmarkFolder;
import org.apache.roller.weblogger.pojos.WeblogCategory;
import org.apache.roller.weblogger.pojos.WeblogEntry;
import org.apache.roller.weblogger.pojos.WeblogEntry.PubStatus;
import org.apache.roller.weblogger.pojos.WeblogEntryComment;
import org.apache.roller.weblogger.pojos.WeblogEntrySearchCriteria;
import org.apache.roller.weblogger.pojos.WeblogHitCount;

/**
 * Service class for weblog-related queries.
 * 
 * This class extracts query logic from Weblog.java (God Class refactoring).
 * Instead of the Weblog POJO accessing business managers directly,
 * this service provides a clean separation of concerns.
 * 
 * Usage:
 * WeblogQueryService queryService =
 * WebloggerFactory.getWeblogger().getWeblogQueryService();
 * List<WeblogEntry> entries = queryService.getRecentWeblogEntries(weblog, null,
 * 10);
 * 
 * @see Weblog
 */
public class WeblogQueryService {

    private static final Log log = LogFactory.getLog(WeblogQueryService.class);
    private static final int MAX_ENTRIES = 100;

    private final WeblogEntryManager weblogEntryManager;
    private final BookmarkManager bookmarkManager;

    /**
     * Constructor with dependency injection.
     */
    public WeblogQueryService(WeblogEntryManager weblogEntryManager, BookmarkManager bookmarkManager) {
        this.weblogEntryManager = weblogEntryManager;
        this.bookmarkManager = bookmarkManager;
    }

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
