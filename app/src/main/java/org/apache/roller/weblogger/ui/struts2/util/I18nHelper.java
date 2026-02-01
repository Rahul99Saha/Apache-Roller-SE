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

import com.opensymphony.xwork2.TextProvider;
import org.apache.commons.text.StringEscapeUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Helper class for internationalization (i18n) support.
 * Encapsulates all text/message localization logic.
 */
public class I18nHelper {
    
    private final TextProvider textProvider;
    
    public I18nHelper(TextProvider textProvider) {
        this.textProvider = textProvider;
    }
    
    /**
     * Get localized text for the given key.
     */
    public String getText(String key) {
        return textProvider.getText(cleanTextKey(key));
    }
    
    /**
     * Get localized text with default value.
     */
    public String getText(String key, String defaultValue) {
        return textProvider.getText(cleanTextKey(key), cleanTextKey(defaultValue));
    }
    
    /**
     * Get localized text with single parameter.
     */
    public String getText(String key, String defaultValue, String param) {
        return textProvider.getText(cleanTextKey(key), cleanTextKey(defaultValue), cleanTextArg(param));
    }
    
    /**
     * Get localized text with multiple parameters.
     */
    public String getText(String key, List<?> args) {
        return textProvider.getText(cleanTextKey(key), cleanArgs(args));
    }
    
    /**
     * Get localized text with array of parameters.
     */
    public String getText(String key, String[] args) {
        return textProvider.getText(cleanTextKey(key), cleanArgs(Arrays.asList(args)));
    }
    
    /**
     * Get localized text with default value and multiple parameters.
     */
    public String getText(String key, String defaultValue, List<?> args) {
        List<Object> cleanedArgs = new ArrayList<>(args.size());
        for (Object el : args) {
            cleanedArgs.add(el instanceof String ? cleanTextArg((String) el) : el);
        }
        return textProvider.getText(cleanTextKey(key), cleanTextKey(defaultValue), cleanedArgs);
    }
    
    /**
     * Get localized text with default value and array of parameters.
     */
    public String getText(String key, String defaultValue, String[] args) {
        String[] cleanedArgs = new String[args.length];
        for (int i = 0; i < args.length; ++i) {
            cleanedArgs[i] = cleanTextArg(args[i]);
        }
        return textProvider.getText(cleanTextKey(key), cleanTextKey(defaultValue), cleanedArgs);
    }
    
    /**
     * Clean text key by escaping HTML and removing potential expressions.
     */
    private static String cleanExpressions(String s) {
        return (s == null || s.contains("${") || s.contains("%{")) ? "" : s;
    }
    
    /**
     * Clean text key for security.
     */
    public static String cleanTextKey(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        // escape HTML
        return StringEscapeUtils.escapeHtml4(cleanExpressions(s));
    }
    
    /**
     * Clean text argument for security.
     */
    public static String cleanTextArg(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return StringEscapeUtils.escapeHtml4(s);
    }
    
    /**
     * Clean list of arguments for security.
     */
    private List<?> cleanArgs(List<?> args) {
        List<Object> cleanedArgs = new ArrayList<>(args.size());
        for (Object arg : args) {
            cleanedArgs.add(arg instanceof String ? cleanTextArg((String) arg) : arg);
        }
        return cleanedArgs;
    }
}
