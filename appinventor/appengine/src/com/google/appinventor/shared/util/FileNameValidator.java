package com.google.appinventor.shared.util;

public final class FileNameValidator {
  private static final int MAX_BYTES = 255;
  private static final int MAX_FILENAME_SIZE = 100;

  private static final String BLOCKED_CHARS = "/\\\\:'\"*?<>|"
      + "\\u0000-\\u001F\\u007F-\\u00A0\\u00AD\\u1680"
      + "\\u2000-\\u200F\\u2028-\\u202E"
      + "\\u205F-\\u2064\\u2066-\\u206F"
      + "\\u3000\\uFEFF";

  public static boolean isValidLengthFilename(String fileName) {
    if (fileName.length() == 0 || fileName.length() > MAX_FILENAME_SIZE) {
      return false;
    }

    int bytes = 0; // UTF-8 length
    for (char ch : fileName.toCharArray()) {
      bytes += ch < 0x80 ? 1
          : ch < 0x800 || (ch >= 0xD800 && ch <= 0xDFFF) ? 2 : 3;
    }
    return bytes > 0 && bytes <= MAX_BYTES;
  }

  public static boolean isValidCharFilename(String fileName) {
    return fileName.matches("[^" + BLOCKED_CHARS + "]*");
  }
}
