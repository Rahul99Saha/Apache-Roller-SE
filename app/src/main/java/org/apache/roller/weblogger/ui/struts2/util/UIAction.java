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

import com.opensymphony.xwork2.ActionSupport;
import org.apache.roller.weblogger.pojos.User;
import org.apache.roller.weblogger.pojos.Weblog;
import org.apache.roller.weblogger.pojos.WeblogPermission;
import org.apache.roller.weblogger.pojos.GlobalPermission;
import org.apache.roller.weblogger.ui.core.util.menu.Menu;
import org.apache.roller.weblogger.ui.core.util.menu.MenuHelper;
import org.apache.struts2.interceptor.RequestAware;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Base Struts2 action class for Roller UI with error/success support.
 * Provides core framework functionality for all UI actions.
 * 
 * Subclasses should extend specialized intermediate classes:
 * - AdminAction: for global administration actions
 * - CoreAction: for authentication and setup actions
 * - EditorAction: for content editing actions
 */
public abstract class UIAction extends ActionSupport
        implements UIActionPreparable, UISecurityEnforced, RequestAware {
    
    // a result that sends the user to an access denied warning
    public static final String DENIED = "access-denied";
    
    // a common result name used to indicate the result should list some data
    public static final String LIST = "list";
    
    // a result for a cancel.
    public static final String CANCEL = "cancel";
    
    // the authenticated user accessing this action, or null if client is not logged in
    protected User authenticatedUser = null;
    
    // the weblog this action is intended to work on, or null if no weblog specified
    protected Weblog actionWeblog = null;
    
    // the weblog handle of the action weblog
    protected String weblog = null;
    
    // action name (used by tabbed menu utility)
    protected String actionName = null;
    
    // the name of the menu this action wants to show, or null for no menu
    protected String desiredMenu = null;
    
    // page title, called by some Tiles JSPs (e.g., tiles-simplepage.jsp)
    protected String pageTitle = null;

    protected String salt = null;
    
    // Helper for i18n support
    protected I18nHelper i18nHelper = null;
    
    // Helper for date/time utilities
    protected DateTimeHelper dateTimeHelper = null;
    
    // Helper for configuration access
    protected ConfigHelper configHelper = null;
    
    // Helper for permission checking
    protected PermissionHelper permissionHelper = null;
    
    @Override
    public void myPrepare() {
        // Initialize helpers if not already done
        if (i18nHelper == null) {
            i18nHelper = new I18nHelper(this);
        }
        if (dateTimeHelper == null) {
            dateTimeHelper = new DateTimeHelper(getLocale());
        }
        if (configHelper == null) {
            configHelper = new ConfigHelper();
        }
        if (permissionHelper == null) {
            permissionHelper = new PermissionHelper();
        }
    }
	
    @Override
	public void setRequest(Map<String, Object> map) {
		this.salt = (String) map.get("salt");
	}

	public String getSalt() {
		return salt;
	}
	
    /**
     * Necessary to avoid showing up "Error setting expression 'salt' with value ...".
     * See also https://issues.apache.org/jira/browse/ROL-2068
     * @param salt previous salt
     */
    public void setSalt(String salt) {
        // no-op
    }

    // default action permissions, user is required
    @Override
    public boolean isUserRequired() {
        return true;
    }
    
    
    // default action permissions, weblog is required
    @Override
    public boolean isWeblogRequired() {
        return true;
    }
    
    // Default is ADMIN for safety, if a subclasser forgets to override this only admins can use.
    @Override
    public List<String> requiredWeblogPermissionActions() {
        return Collections.singletonList(WeblogPermission.ADMIN);
    }

    @Override
    public List<String> requiredGlobalPermissionActions() {
        return Collections.singletonList(GlobalPermission.LOGIN);
    }
    
    
    // convenient way to tell if user being dealt with is an admin
    public boolean isUserIsAdmin() {
        return permissionHelper.isUserAdmin(getAuthenticatedUser());
    }

    /**
     * Cancel.
     *
     * @return "CANCEL" string constant.
     */
    public String cancel() {
        return CANCEL;
    }

    public String getSiteURL() {
        return configHelper.getSiteURL();
    }
    
    public String getAbsoluteSiteURL() {
        return configHelper.getAbsoluteSiteURL();
    }
    
    public String getProp(String key) {
        return configHelper.getProp(key);
    }
    
    public boolean getBooleanProp(String key) {
        return configHelper.getBooleanProp(key);
    }
    
    public int getIntProp(String key) {
        return configHelper.getIntProp(key);
    }

    @Override
    public String getText(String aTextName) {
        return i18nHelper.getText(aTextName);
    }

    @Override
    public String getText(String aTextName, String defaultValue) {
        return i18nHelper.getText(aTextName, defaultValue);
    }

    @Override
    public String getText(String aTextName, String defaultValue, String obj) {
        return i18nHelper.getText(aTextName, defaultValue, obj);
    }

    @Override
    public String getText(String aTextName, List<?> args) {
        return i18nHelper.getText(aTextName, args);
    }

    @Override
    public String getText(String key, String[] args) {
        return i18nHelper.getText(key, args);
    }

    @Override
    public String getText(String aTextName, String defaultValue, List<?> args) {
        return i18nHelper.getText(aTextName, defaultValue, args);
    }

    @Override
    public String getText(String key, String defaultValue, String[] args) {
        return i18nHelper.getText(key, defaultValue, args);
    }

    public void addError(String errorKey) {
        addActionError(getText(errorKey));
    }
    
    public void addError(String errorKey, String param) {
        addActionError(getText(errorKey, errorKey, param));
    }
    
    public void addError(String errorKey, List<?> args) {
        addActionError(getText(errorKey, args));
    }
    
    /**
     * This simply returns the result of hasActionErrors() but we need it
     * because without it you can't easily check if there were errors since
     * you can't call a hasXXX() method via OGNL.
     */
    public boolean errorsExist() {
        return hasActionErrors();
    }
    
    
    public void addMessage(String msgKey) {
        addActionMessage(getText(msgKey));
    }
    
    public void addMessage(String msgKey, String param) {
        addActionMessage(getText(msgKey, msgKey, param));
    }
    
    public void addMessage(String msgKey, List<?> args) {
        addActionMessage(getText(msgKey, args));
    }
    
    /**
     * This simply returns the result of hasActionMessages() but we need it
     * because without it you can't easily check if there were messages since
     * you can't call a hasXXX() method via OGNL.
     */
    public boolean messagesExist() {
        return hasActionMessages();
    }
    

    public User getAuthenticatedUser() {
        return authenticatedUser;
    }

    public void setAuthenticatedUser(User authenticatedUser) {
        this.authenticatedUser = authenticatedUser;
    }

    public Weblog getActionWeblog() {
        return actionWeblog;
    }

    public void setActionWeblog(Weblog workingWeblog) {
        this.actionWeblog = workingWeblog;
    }

    public String getWeblog() {
        return weblog;
    }

    public void setWeblog(String weblog) {
        this.weblog = weblog;
    }
    
    public String getPageTitle() {
        return getText(pageTitle);
    }

    public void setPageTitle(String pageTitle) {
        // disabled by default as it causes page titles not
        // to update on chain actions defined in struts.xml
        // override in subclasses where you want this to occur.
        // this.pageTitle = pageTitle;
    }

    public String getActionName() {
        return this.actionName;
    }
    
    public void setActionName(String actionName) {
        this.actionName = actionName;
    }

    public String getDesiredMenu() {
        return desiredMenu;
    }

    public void setDesiredMenu(String desiredMenu) {
        this.desiredMenu = desiredMenu;
    }
    
    public Menu getMenu() {
        return MenuHelper.getMenu(getDesiredMenu(), getActionName(), getAuthenticatedUser(), getActionWeblog());
    }
    
    
    public String getShortDateFormat() {
        return dateTimeHelper.getShortDateFormat();
    }
    
    public String getMediumDateFormat() {
        return dateTimeHelper.getMediumDateFormat();
    }
    
    public List<Locale> getLocalesList() {
        return dateTimeHelper.getLocalesList();
    }
    
    public List<String> getTimeZonesList() {
        return dateTimeHelper.getTimeZonesList();
    }
    
    public List<Integer> getHoursList() {
        return dateTimeHelper.getHoursList();
    }
    
    public List<Integer> getMinutesList() {
        return dateTimeHelper.getMinutesList();
    }
    
    public List<Integer> getSecondsList() {
        return dateTimeHelper.getSecondsList();
    }
    
    public List<KeyValueObject> getCommentDaysList() {
        
        List<KeyValueObject> opts = new ArrayList<>();

        opts.add(new KeyValueObject(-1, getText("weblogEdit.commentsNotAllowed")));
        opts.add(new KeyValueObject(0, getText("weblogEdit.unlimitedCommentDays")));
        opts.add(new KeyValueObject(3, getText("weblogEdit.days3")));
        opts.add(new KeyValueObject(7, getText("weblogEdit.days7")));
        opts.add(new KeyValueObject(14, getText("weblogEdit.days14")));
        opts.add(new KeyValueObject(30, getText("weblogEdit.days30")));
        opts.add(new KeyValueObject(60, getText("weblogEdit.days60")));
        opts.add(new KeyValueObject(90, getText("weblogEdit.days90")));
        
        return opts;
    }

    
    private static String cleanExpressions(String s) {
        return (s == null || s.contains("${") || s.contains("%{")) ? "" : s;
    }

    public static String cleanTextKey(String s) {
        return I18nHelper.cleanTextKey(s);
    }

    public static String cleanTextArg(String s) {
        return I18nHelper.cleanTextArg(s);
    }

    private List<?> cleanArgs(List<?> args) {
        List<Object> cleanedArgs = new ArrayList<>(args.size());
        for (Object arg : args) {
            cleanedArgs.add(arg instanceof String ? cleanTextArg((String) arg) : arg);
        }
        return cleanedArgs;
    }
}
