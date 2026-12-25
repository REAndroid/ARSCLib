/*
 *  Copyright (C) 2022 github.com/REAndroid
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.reandroid.arsc.coder;

import com.reandroid.utils.HexUtil;

public class XmlSanitizer {

    public static String escapeQuote(String text){
        text = quoteWhitespace(text);
        text = escapeSpecialCharacter(text);
        return text;
    }
    public static String unEscapeUnQuote(String text){
        if(text == null || text.length() < 2){
            return text;
        }
        char first = text.charAt(0);
        if(first == '"'){
            return unQuoteWhitespace(text);
        }
        return unEscapeSpecialCharacter(text);
    }
    public static String escapeSpecialCharacter(String text){
        if(shouldEscapeSpecial(text)){
            text = '\\' + text;
        }
        return text;
    }
    public static String escapeDecodedValue(String text){
        if(shouldEscapeDecoded(text) || shouldEscapeSpecial(text)){
            text = '\\' + text;
        }
        return text;
    }
    public static String unEscapeSpecialCharacter(String text){
        if(shouldUnEscape(text)){
            text = text.substring(1);
        }
        return text;
    }
    public static String quoteWhitespace(String text){
        if(!shouldQuote(text)){
            return text;
        }
        return "\"" + text + "\"";
    }
    public static String unQuoteWhitespace(String text){
        if(!shouldUnQuote(text)){
            return text;
        }
        return text.substring(1, text.length()-1);
    }

    /**
     * Escapes characters that xml does not allow in a name without prefix,
     * as _xHHHH_ (the format of SQL/XML, ISO/IEC 9075-14).
     * For example ":tint" becomes "_x003A_tint"
     * */
    public static String escapeName(String name){
        if(name == null){
            return null;
        }
        StringBuilder builder = null;
        int length = name.length();
        for(int i = 0; i < length; i++){
            char ch = name.charAt(i);
            boolean valid = i == 0 ? isNameStart(ch) : isNamePart(ch);
            if(valid && !looksEscapedName(name, i)){
                if(builder != null){
                    builder.append(ch);
                }
                continue;
            }
            if(builder == null){
                builder = new StringBuilder(length + 7);
                builder.append(name, 0, i);
            }
            builder.append("_x");
            builder.append(HexUtil.toHex(null, ch, 4).toUpperCase());
            builder.append('_');
        }
        return builder == null ? name : builder.toString();
    }
    public static String unEscapeName(String name){
        if(name == null || !name.contains("_x")){
            return name;
        }
        int length = name.length();
        StringBuilder builder = new StringBuilder(length);
        int i = 0;
        while(i < length){
            int end = i + 6;
            if(end < length && name.charAt(end) == '_' && looksEscapedName(name, i)){
                builder.append((char) Integer.parseInt(name.substring(i + 2, end), 16));
                i = end + 1;
            }else {
                builder.append(name.charAt(i));
                i++;
            }
        }
        return builder.toString();
    }
    private static boolean looksEscapedName(String name, int offset){
        int end = offset + 6;
        if(end > name.length() || !name.startsWith("_x", offset)){
            return false;
        }
        for(int i = offset + 2; i < end; i++){
            if(!HexUtil.isHexChar(name.charAt(i))){
                return false;
            }
        }
        return true;
    }
    // See NameStartChar on https://www.w3.org/TR/xml/#NT-NameStartChar, without ':'
    private static boolean isNameStart(char ch){
        return (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || ch == '_'
                || (ch >= 0xC0 && ch <= 0x2FF && ch != 0xD7 && ch != 0xF7)
                || (ch >= 0x370 && ch <= 0x1FFF && ch != 0x37E)
                || ch == 0x200C || ch == 0x200D
                || (ch >= 0x2070 && ch <= 0x218F)
                || (ch >= 0x2C00 && ch <= 0x2FEF)
                || (ch >= 0x3001 && ch <= 0xD7FF)
                || (ch >= 0xF900 && ch <= 0xFDCF)
                || (ch >= 0xFDF0 && ch <= 0xFFFD);
    }
    private static boolean isNamePart(char ch){
        return isNameStart(ch)
                || (ch >= '0' && ch <= '9')
                || ch == '-' || ch == '.' || ch == 0xB7
                || (ch >= 0x300 && ch <= 0x36F)
                || ch == 0x203F || ch == 0x2040;
    }
    private static boolean shouldUnEscape(String text){
        if(text == null || text.length() < 2){
            return false;
        }
        if(text.charAt(0) != '\\'){
            return false;
        }
        return isAlreadyEscaped(text, 1)
                || looksDecoded(text, 1)
                || startsWithSpecialCharacter(text, 1);
    }
    private static boolean shouldEscapeSpecial(String text){
        if(text == null || text.length() == 0){
            return false;
        }
        return isAlreadyEscaped(text, 0)
                || startsWithSpecialCharacter(text, 0);
    }
    private static boolean shouldEscapeDecoded(String text){
        if(text == null || text.length() == 0){
            return false;
        }
        return looksDecoded(text, 0);
    }
    private static boolean isAlreadyEscaped(String text, int offset){
        int len = text.length();
        if(len <= offset){
            return false;
        }
        return text.charAt(offset) == '\\';
    }
    private static boolean looksDecoded(String text, int offset){
        int len = text.length();
        if(len <= offset || len > 14){
            return false;
        }
        if(!looksNumber(text, offset) && !isBoolean(text, offset)){
            return false;
        }
        return ValueCoder.encode(text.substring(offset)) != null;
    }
    private static boolean isBoolean(String text, int offset){
        text = text.substring(offset);
        return "true".equals(text)
                || "false".equals(text);
    }
    private static boolean looksNumber(String text, int offset){
        char ch = text.charAt(offset);
        if(isNumber(ch)){
            return true;
        }
        offset ++;
        if(offset == text.length() || ch != '-'){
            return false;
        }
        ch = text.charAt(offset);
        return isNumber(ch);
    }
    private static boolean isNumber(char ch){
        return ch <= '9' && ch >= '0';
    }
    private static boolean startsWithSpecialCharacter(String text, int offset){
        if(text.length() < offset + 2){
            return false;
        }
        return isSpecialCharacter(text.charAt(offset));
    }
    private static boolean shouldUnQuote(String text){
        if(text == null || text.length() < 3){
            return false;
        }
        if(text.charAt(0) != '"' || text.charAt(text.length() -1) != '"'){
            return false;
        }
        return isWhiteSpace(text, 1) || isQuotedWhiteSpace(text, 1);
    }
    private static boolean shouldQuote(String text){
        if(text == null){
            return false;
        }
        return isWhiteSpace(text, 0) || isQuotedWhiteSpace(text, 0);
    }
    private static boolean isQuotedWhiteSpace(String text, int offset){
        if(text == null){
            return false;
        }
        int len = text.length();
        if(len <= offset){
            return false;
        }
        len = len - offset - 1;
        if(text.charAt(offset) != '"'){
            return false;
        }
        if(text.charAt(len) != '"'){
            return false;
        }
        return isWhiteSpace(text, offset + 1);
    }
    private static boolean isWhiteSpace(String text, int offset){
        if(text == null){
            return false;
        }
        int len = text.length() - 1;
        if(len <= offset){
            return false;
        }
        char[] chars = text.toCharArray();
        len = chars.length - offset;
        for(int i = offset; i < len; i++){
            if(!isWhiteSpace(chars[i])){
                return false;
            }
        }
        return true;
    }
    private static boolean isWhiteSpace(char ch){
        switch (ch){
            case ' ':
            case '\n':
            case '\r':
            case '\t':
                return true;
            default:
                return false;
        }
    }
    private static boolean isSpecialCharacter(char ch){
        switch (ch){
            case '@':
            case '?':
            case '#':
                return true;
            default:
                return false;
        }
    }

}
