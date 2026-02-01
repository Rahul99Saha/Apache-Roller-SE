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

import org.apache.roller.weblogger.pojos.GlobalPermission;
import org.apache.roller.weblogger.pojos.WeblogPermission;

import java.util.Collections;
import java.util.List;

/**
 * Base class for editor UI actions requiring weblog-specific context.
 * Used for content creation, editing, and management within a weblog.
 * 
 * Subclasses: Entries, EntryEdit, EntryRemove, Comments, Categories, CategoryEdit,
 * CategoryRemove, Bookmarks, BookmarkEdit, BookmarksImport, Templates, TemplateEdit,
 * StylesheetEdit, ThemeEdit, WeblogConfig, WeblogRemove, MediaFileBase, Members,
 * MembersInvite, MemberResign, Pings, Maintenance, FolderEdit
 */
public abstract class EditorAction extends UIAction {
    
    /**
     * Editor actions require a weblog context.
     */
    @Override
    public boolean isWeblogRequired() {
        return true;
    }
    
    /**
     * Editor actions don't require specific global permissions (weblog permissions are checked).
     */
    @Override
    public List<String> requiredGlobalPermissionActions() {
        return Collections.singletonList(GlobalPermission.LOGIN);
    }
    
    /**
     * Editor actions require admin permission for the weblog by default.
     * Subclasses can override for more specific permission requirements.
     */
    @Override
    public List<String> requiredWeblogPermissionActions() {
        return Collections.singletonList(WeblogPermission.ADMIN);
    }
}
