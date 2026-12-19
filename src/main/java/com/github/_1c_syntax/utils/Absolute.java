/*
 * This file is a part of 1c-syntax utils.
 *
 * Copyright (c) 2018-2026
 * Alexey Sosnoviy <labotamy@gmail.com>, Nikita Fedkin <nixel2007@gmail.com> and contributors
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 *
 * 1c-syntax utils is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3.0 of the License, or (at your option) any later version.
 *
 * 1c-syntax utils is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with 1c-syntax utils.
 */
package com.github._1c_syntax.utils;

import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Приведение файловых путей и URI к каноническому абсолютному виду.
 *
 * <p>Утилита сглаживает различия в записи одного и того же файла, из-за которых он иначе выглядел
 * бы как разные ресурсы: относительные пути разворачиваются в абсолютные, символические ссылки и
 * сегменты {@code .}/{@code ..} схлопываются через каноникализацию файла, регистр и разделители
 * приводятся к виду файловой системы. Для {@code file:}-URI дополнительно нормализуется
 * процентное кодирование спецсимволов и восстанавливается authority, чтобы форма URI совпадала с
 * той, что отдаёт JDK для канонического файла. Компонент {@code #fragment} сохраняется для всех
 * схем, а {@code ?query} — для {@code file:}-URI, при этом каноникализируется базовый путь файла.
 *
 * <p>Благодаря этому URI/путь можно использовать как стабильный ключ (например, документа в
 * рабочей области), не опасаясь, что тот же файл придёт в другой записи.
 */
@UtilityClass
public final class Absolute {

  private static final int ASCII_UPPER_BOUND = 0x80;
  private static final int PERCENT_TRIPLET_LENGTH = 3;
  private static final int SECOND_HEX_OFFSET = 2;
  private static final String FILE_SCHEME = "file";
  private static final String FILE_SCHEME_PREFIX = "file:";
  private static final String SAFE_QUERY_OR_FRAGMENT_PUNCTUATION = "-._~!$&'()*+,;=:@/?";
  private static final HexFormat UPPER_HEX = HexFormat.of().withUpperCase();
  private static final boolean[] SAFE_QUERY_OR_FRAGMENT_CHARS = createSafeQueryOrFragmentChars();

  /**
   * Разбирает строковый URI и приводит его к каноническому абсолютному виду.
   *
   * <p>Если строка не является корректным URL, она интерпретируется как {@link URI} и обрабатывается
   * через {@link #uri(URI)}. Компонент {@code #fragment} сохраняется для всех схем, а {@code ?query}
   * — для {@code file:}-URI.
   *
   * @param uri строковое представление URI
   * @return канонический абсолютный URI
   */
  public static URI uri(String uri) {
    var fragmentIndex = uri.indexOf('#');
    var basePart = fragmentIndex >= 0 ? uri.substring(0, fragmentIndex) : uri;
    var rawFragment = fragmentIndex >= 0 ? uri.substring(fragmentIndex + 1) : null;

    String rawQuery = null;
    if (isFileSchemePrefix(basePart)) {
      var queryIndex = basePart.indexOf('?');
      if (queryIndex >= 0) {
        rawQuery = basePart.substring(queryIndex + 1);
        basePart = basePart.substring(0, queryIndex);
      }
    }

    URI canonicalBase;
    try {
      var url = new URL(basePart.replace("+", "%2B").replace("%%", "%25%"));
      var decodedPath = URLDecoder.decode(url.getPath(), StandardCharsets.UTF_8);
      var decodedUri = new URI(
        url.getProtocol(),
        url.getUserInfo(),
        url.getHost(),
        url.getPort(),
        decodedPath,
        url.getQuery(),
        null
      );

      canonicalBase = checkFileAuthorityAndReturnURI(decodedUri);
    } catch (MalformedURLException | URISyntaxException e) {
      canonicalBase = uri(URI.create(basePart));
    }

    return appendQueryAndFragment(canonicalBase, rawQuery, rawFragment);
  }

  /**
   * Приводит URI к каноническому абсолютному виду, нормализуя процентное кодирование пути и,
   * для {@code file:}-URI без authority, восстанавливая её через каноникализацию файла.
   * Компонент {@code #fragment} сохраняется для всех схем, а {@code ?query} — для иерархических
   * {@code file:}-URI.
   *
   * @param uri исходный URI
   * @return канонический абсолютный URI
   */
  public static URI uri(URI uri) {
    var scheme = uri.getScheme();
    var rawFragment = uri.getRawFragment();

    if (isFileScheme(scheme) && !uri.isOpaque()) {
      var rawQuery = uri.getRawQuery();
      var encodedPath = encodePath(Objects.requireNonNullElse(uri.getPath(), ""));
      String basePart;
      if (uri.getRawAuthority() != null) {
        basePart = "//" + uri.getRawAuthority() + encodedPath;
      } else if (encodedPath.startsWith("//")) {
        basePart = "//" + encodedPath;
      } else {
        basePart = encodedPath;
      }
      var decodedUri = URI.create(scheme + ":" + basePart);
      var canonicalBase = checkFileAuthorityAndReturnURI(decodedUri);
      return appendQueryAndFragment(canonicalBase, rawQuery, rawFragment);
    }

    var decodedUri = URI.create(scheme + ":" + encodePath(uri.getSchemeSpecificPart()));
    var canonicalBase = checkFileAuthorityAndReturnURI(decodedUri);
    return appendQueryAndFragment(canonicalBase, null, rawFragment);
  }

  /**
   * Возвращает канонический абсолютный URI файла.
   *
   * @param file исходный файл
   * @return канонический абсолютный {@code file:}-URI
   */
  public static URI uri(File file) {
    return uri(path(file).toUri());
  }

  /**
   * Возвращает канонический абсолютный путь по его строковому представлению.
   *
   * @param path строковое представление пути
   * @return канонический абсолютный путь
   */
  public static Path path(String path) {
    return path(Path.of(path));
  }

  /**
   * Возвращает канонический абсолютный путь к файлу, на который указывает URI.
   *
   * @param uri исходный URI
   * @return канонический абсолютный путь
   */
  public static Path path(URI uri) {
    return path(Path.of(uri(uri)));
  }

  /**
   * Возвращает канонический абсолютный путь для переданного {@link Path}.
   *
   * @param path исходный путь
   * @return канонический абсолютный путь
   */
  public static Path path(Path path) {
    return path(path.toFile());
  }

  /**
   * Возвращает канонический абсолютный путь файла: разворачивает символические ссылки и
   * сегменты {@code .}/{@code ..}, приводит запись к виду файловой системы.
   *
   * @param file исходный файл
   * @return канонический абсолютный путь
   */
  @SneakyThrows
  public static Path path(File file) {
    return file.getCanonicalFile().toPath().toAbsolutePath();
  }

  private static String encodePath(String path) {
    return path
      .replace("%", "%25")
      .replace(" ", "%20")
      .replace("#", "%23")
      .replace("+", "%2B")
      .replace(",", "%2C")
      .replace("[", "%5B")
      .replace("]", "%5D")
      .replace("?", "%3F")
      .replace("{", "%7B")
      .replace("}", "%7D")
      .replace(":", "%3A")
      .replace("\"", "%22")
      .replace("\\", "%5C")
      .replace("^", "%5E")
      ;
  }

  private static URI checkFileAuthorityAndReturnURI(URI uri) {
    if (isFileScheme(uri.getScheme()) && uri.getAuthority() == null) {
      return path(new File(uri)).toUri();
    }

    return uri;
  }

  private static boolean isFileScheme(@Nullable String scheme) {
    return FILE_SCHEME.equalsIgnoreCase(scheme);
  }

  private static boolean isFileSchemePrefix(String uri) {
    return uri.regionMatches(true, 0, FILE_SCHEME_PREFIX, 0, FILE_SCHEME_PREFIX.length());
  }

  private static URI appendQueryAndFragment(
    URI baseUri,
    @Nullable String rawQuery,
    @Nullable String rawFragment
  ) {
    if (rawQuery == null && rawFragment == null) {
      return baseUri;
    }

    var result = new StringBuilder(baseUri.toString());
    if (rawQuery != null) {
      result.append('?').append(encodeQueryOrFragment(rawQuery));
    }
    if (rawFragment != null) {
      result.append('#').append(encodeQueryOrFragment(rawFragment));
    }
    return URI.create(result.toString());
  }

  private static String encodeQueryOrFragment(String component) {
    var result = new StringBuilder(component.length());
    var length = component.length();
    var index = 0;
    while (index < length) {
      var ch = component.charAt(index);
      if (ch == '%' && isValidPercentTriplet(component, index)) {
        result.append(component, index, index + PERCENT_TRIPLET_LENGTH);
        index += PERCENT_TRIPLET_LENGTH;
      } else if (ch < ASCII_UPPER_BOUND && SAFE_QUERY_OR_FRAGMENT_CHARS[ch]) {
        result.append(ch);
        index++;
      } else {
        var charCount = Character.charCount(component.codePointAt(index));
        appendPercentEncoded(result, component.substring(index, index + charCount));
        index += charCount;
      }
    }
    return result.toString();
  }

  private static boolean isValidPercentTriplet(String value, int index) {
    return index + SECOND_HEX_OFFSET < value.length()
      && HexFormat.isHexDigit(value.charAt(index + 1))
      && HexFormat.isHexDigit(value.charAt(index + SECOND_HEX_OFFSET));
  }

  private static void appendPercentEncoded(StringBuilder result, String value) {
    for (var b : value.getBytes(StandardCharsets.UTF_8)) {
      result.append('%').append(UPPER_HEX.toHexDigits(b));
    }
  }

  private static boolean[] createSafeQueryOrFragmentChars() {
    var table = new boolean[ASCII_UPPER_BOUND];
    for (char c = 'a'; c <= 'z'; c++) {
      table[c] = true;
    }
    for (char c = 'A'; c <= 'Z'; c++) {
      table[c] = true;
    }
    for (char c = '0'; c <= '9'; c++) {
      table[c] = true;
    }
    for (int i = 0; i < SAFE_QUERY_OR_FRAGMENT_PUNCTUATION.length(); i++) {
      table[SAFE_QUERY_OR_FRAGMENT_PUNCTUATION.charAt(i)] = true;
    }
    return table;
  }
}
