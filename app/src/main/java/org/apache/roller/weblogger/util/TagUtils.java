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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.apache.commons.lang3.StringUtils;

/**
 * Tag utility methods extracted from Utilities.java.
 * 
 * This class provides focused tag processing operations including:
 * - Splitting strings into tags
 * - Normalizing tags (lowercasing, removing invalid characters)
 * - Stripping invalid tag characters
 * 
 * Part of the God Component refactoring to improve package cohesion.
 */
public final class TagUtils {

    /**
     * Characters used to split tag strings.
     */
    public static final String TAG_SPLIT_CHARS = " ,\n\r\f\t";

    private TagUtils() {
        // Utility class - prevent instantiation
    }

    /**
     * Split a space/comma separated string into a list of tags.
     * 
     * @param tags String holding space/comma separated list of tags
     * @return List of strings, one string for each tag
     */
    public static List<String> splitStringAsTags(String tags) {
        String[] tagsarr = StringUtils.split(tags, TAG_SPLIT_CHARS);
        if (tagsarr == null) {
            return Collections.emptyList();
        }
        return Arrays.asList(tagsarr);
    }

    /**
     * Normalize a tag by stripping invalid characters and converting to lowercase.
     * 
     * @param tag    Tag to normalize
     * @param locale Locale for lowercasing (null for default)
     * @return Normalized tag
     */
    public static String normalizeTag(String tag, Locale locale) {
        tag = stripInvalidTagCharacters(tag);
        return locale == null ? tag.toLowerCase() : tag.toLowerCase(locale);
    }

    /**
     * Normalize a tag using the default locale.
     * 
     * @param tag Tag to normalize
     * @return Normalized tag
     */
    public static String normalizeTag(String tag) {
        return normalizeTag(tag, null);
    }

    /**
     * Strip invalid characters from a tag string.
     * Valid characters are ASCII printable characters (33-126) and Unicode
     * identifier chars.
     * Quotes and commas are always removed.
     * 
     * @param tag Tag to process
     * @return Tag with invalid characters removed
     * @throws NullPointerException if tag is null
     */
    public static String stripInvalidTagCharacters(String tag) {
        if (tag == null) {
            throw new NullPointerException();
        }

        StringBuilder sb = new StringBuilder();
        char[] charArray = tag.toCharArray();
        for (int i = 0; i < charArray.length; i++) {
            char c = charArray[i];

            // fast-path exclusions quotes and commas are obvious
            // 34 = double-quote, 44 = comma
            switch (c) {
                case 34:
                case 44:
                    continue;
                default:
                    // fall through to validation below
            }

            if ((33 <= c && c <= 126) || Character.isUnicodeIdentifierPart(c)
                    || Character.isUnicodeIdentifierStart(c)) {
                sb.append(charArray[i]);
            }
        }
        return sb.toString();
    }
}
