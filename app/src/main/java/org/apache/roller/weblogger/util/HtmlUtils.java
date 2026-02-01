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

package org.apache.roller.weblogger.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;

/**
 * HTML utility methods extracted from Utilities.java.
 * 
 * This class provides focused HTML processing operations including:
 * - HTML escaping and unescaping
 * - HTML tag removal
 * - Adding nofollow to links
 * - Autoformatting text
 * 
 * Part of the God Component refactoring to improve package cohesion.
 */
public final class HtmlUtils {

    private static final Pattern LINK_PATTERN = Pattern.compile(
            "<a href=.*?>", Pattern.CASE_INSENSITIVE);

    private HtmlUtils() {
        // Utility class - prevent instantiation
    }

    /**
     * Escape, but do not replace HTML. The default behaviour is to escape
     * ampersands.
     * 
     * @param s String to escape
     * @return Escaped string
     */
    public static String escapeHTML(String s) {
        return escapeHTML(s, true);
    }

    /**
     * Escape, but do not replace HTML.
     * 
     * @param s               String to escape
     * @param escapeAmpersand Optionally escape ampersands (&amp;).
     * @return Escaped string
     */
    public static String escapeHTML(String s, boolean escapeAmpersand) {
        if (s == null) {
            return null;
        }
        // got to do amp's first so we don't double escape
        if (escapeAmpersand) {
            s = StringUtils.replace(s, "&", "&amp;");
        }
        s = StringUtils.replace(s, "&nbsp;", " ");
        s = StringUtils.replace(s, "\"", "&quot;");
        s = StringUtils.replace(s, "<", "&lt;");
        s = StringUtils.replace(s, ">", "&gt;");
        return s;
    }

    /**
     * Unescape HTML entities.
     * 
     * @param str String to unescape
     * @return Unescaped string
     */
    public static String unescapeHTML(String str) {
        return StringEscapeUtils.unescapeHtml4(str);
    }

    /**
     * Remove occurrences of html, defined as any text between the characters
     * "&lt;" and "&gt;". Replace any HTML tags with a space.
     * 
     * @param str String to process
     * @return String with HTML removed
     */
    public static String removeHTML(String str) {
        return removeHTML(str, true);
    }

    /**
     * Remove occurrences of html, defined as any text between the characters
     * "&lt;" and "&gt;". Optionally replace HTML tags with a space.
     * 
     * @param str      String to process
     * @param addSpace Whether to add space where tags were removed
     * @return String with HTML removed
     */
    public static String removeHTML(String str, boolean addSpace) {
        if (str == null) {
            return "";
        }
        StringBuilder ret = new StringBuilder(str.length());
        int start = 0;
        int beginTag = str.indexOf('<');
        int endTag = 0;
        if (beginTag == -1) {
            return str;
        }

        while (beginTag >= start) {
            if (beginTag > 0) {
                ret.append(str.substring(start, beginTag));

                // replace each tag with a space (looks better)
                if (addSpace) {
                    ret.append(" ");
                }
            }
            endTag = str.indexOf('>', beginTag);

            // if endTag found move "cursor" forward
            if (endTag > -1) {
                start = endTag + 1;
                beginTag = str.indexOf('<', start);
            }
            // if no endTag found, get rest of str and break
            else {
                ret.append(str.substring(beginTag));
                break;
            }
        }
        // append everything after the last endTag
        if (endTag > -1 && endTag + 1 < str.length()) {
            ret.append(str.substring(endTag + 1));
        }
        return ret.toString().trim();
    }

    /**
     * Run both removeHTML and escapeHTML on a string.
     * 
     * @param s String to be run through removeHTML and escapeHTML.
     * @return String with HTML removed and HTML special characters escaped.
     */
    public static String removeAndEscapeHTML(String s) {
        if (s == null) {
            return "";
        } else {
            return escapeHTML(removeHTML(s));
        }
    }

    /**
     * Autoformat: converts newlines to HTML line breaks.
     * 
     * @param s String to format
     * @return Formatted string with &lt;br /&gt; tags
     */
    public static String autoformat(String s) {
        if (s == null) {
            return null;
        }
        return StringUtils.replace(s, "\n", "<br />");
    }

    /**
     * Add rel="nofollow" string to all links in HTML.
     * Code originally from Pebble project.
     * 
     * @param html HTML string to process
     * @return HTML with nofollow added to links
     */
    public static String addNofollow(String html) {
        if (html == null || html.length() == 0) {
            return html;
        }
        Matcher m = LINK_PATTERN.matcher(html);
        StringBuilder buf = new StringBuilder();
        while (m.find()) {
            int start = m.start();
            int end = m.end();
            String link = html.substring(start, end);
            buf.append(html.substring(0, start));
            if (link.contains("rel=\"nofollow\"")) {
                buf.append(link.substring(0, link.length() - 1)
                        + " rel=\"nofollow\">");
            } else {
                buf.append(link);
            }
            html = html.substring(end, html.length());
            m = LINK_PATTERN.matcher(html);
        }
        buf.append(html);
        return buf.toString();
    }

    /**
     * Extract (keep) JUST the HTML tags from the String.
     * 
     * @param str String to extract HTML from
     * @return String containing only HTML tags
     */
    public static String extractHTML(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder ret = new StringBuilder(str.length());
        int start = 0;
        int beginTag = str.indexOf('<');
        int endTag = 0;
        if (beginTag == -1) {
            return str;
        }

        while (beginTag >= start) {
            endTag = str.indexOf('>', beginTag);

            // if endTag found, keep tag
            if (endTag > -1) {
                ret.append(str.substring(beginTag, endTag + 1));

                // move start forward and find another tag
                start = endTag + 1;
                beginTag = str.indexOf('<', start);
            }
            // if no endTag found, break
            else {
                break;
            }
        }
        return ret.toString();
    }
}
