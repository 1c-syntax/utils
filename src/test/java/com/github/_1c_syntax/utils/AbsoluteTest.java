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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.io.File;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbsoluteTest {

  @Test
  void testUriFromFile() {
    // given
    var file = new File("/fake.bsl");

    // when
    var uriFromUri = Absolute.uri(file.toURI());
    var uriFromFile = Absolute.uri(file);

    // then
    assertThat(uriFromUri).isEqualTo(uriFromFile);
    assertThat(uriFromFile).hasScheme("file");
    assertThat(uriFromFile.getPath()).endsWith("fake.bsl");
  }

  @Test
  void testUriFromString() {
    // given
    var uriString = "file:///fake.bsl";

    // when
    var uriFromString = Absolute.uri(uriString);
    var uriFromFile = Absolute.uri(new File(URI.create(uriString)));

    // then
    assertThat(uriFromString).isEqualTo(uriFromFile);
    assertThat(uriFromFile).hasScheme("file");
    assertThat(uriFromFile.getPath()).endsWith("fake.bsl");
  }

  @Test
  void testUNCURI() {
    // given
    var uriString = "file://server/c%24/fake.bsl";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri)
      .hasScheme("file")
      .hasHost("server")
    ;
    assertThat(uri.getPath())
      .endsWith("fake.bsl")
      .contains("$")
    ;
  }

  @Test
  void testStringWithPlus() {
    // given
    var uriString = "file:///git/some+thing.os";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri)
      .hasScheme("file");

    assertThat(uri.getPath())
      .endsWith("some+thing.os");
  }

  @Test
  void testEscapedSymbols() {
    // given
    var uriString = "file:///git/1_Тест-Набор.Со+Странным^Именем_1,.os";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri)
      .hasScheme("file");

    assertThat(uri.getPath())
      .endsWith("1_Тест-Набор.Со+Странным^Именем_1,.os");
  }

  @Test
  void testEscapedSymbolsURI() {
    // given
    var file = new File("/git/1_Тест-Набор.Со+Странным^Именем_1,.os");
    var uriFromFile = file.toURI();

    // when
    var uri = Absolute.uri(uriFromFile);

    // then
    assertThat(uri)
      .hasScheme("file");

    assertThat(uri.getPath())
      .endsWith("1_Тест-Набор.Со+Странным^Именем_1,.os");
  }

  @Test
  void testUNCWithPortURI() {
    // given
    var uriString = "file://server:1234/c%24/fake.bsl";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri)
      .hasScheme("file")
      .hasHost("server")
      .hasPort(1234)
    ;
    assertThat(uri.getPath())
      .endsWith("fake.bsl")
      .contains("$")
    ;
  }

  @Test
  void testUriFromUntitledSchema() {
    // given
    var uriString = "untitled:///fake.bsl";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri).hasScheme("untitled");
    assertThat(uri.getPath()).endsWith("fake.bsl");
  }

  @Test
  void testUriFromUntitledFromVSC() {
    // given
    var uriString = "untitled:Untitled-1";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri).hasScheme("untitled");
  }

  @Test
  void testUriFromStringWithSpaces() {
    // given
    var uriString = "file:///fake%20path/fake.bsl";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri.getPath()).endsWith("fake.bsl");
  }

  @Test
  void testUriFromStringWithBrackets() {
    // given
    var uriString = "file://server/fake%20path_кириллица/[some]fake.bsl";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri.toString()).doesNotContain("[");
    assertThat(uri.toString()).doesNotContain("]");
  }

  @Test
  void testUriFromGitLens() {
    // given
    var uriString = "gitlens://d5ff5b3/d%3A/git/repo/src/cf/Documents/Some/Ext/ObjectModule.bsl?%7B%22path%22%3A%22%2Fd%3A%2Fgit%2Frepo%2Fsrc%2Fcf%2FDocuments%2FSome%2FExt%2FObjectModule.bsl%22%2C%22ref%22%3A%22d5ff5b3c52bdd1f26f838944ec99f62346d2771b%22%2C%22repoPath%22%3A%22d%3A%2Fgit%2Frepo%22%7D";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri.getPath()).endsWith("\"repoPath\":\"d:/git/repo\"}");
  }

  @Test
  void testUriFromGit() {
    // given
    var uriString = "git:/e%3A/user/repo/Some/Module.bsl?%7B%22path%22%3A%22e%3A%5C%5Cuser%5C%5Crepo%5C%5CSome%5C%5CModule.bsl%22%2C%22ref%22%3A%22~%22%7D";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri.getPath()).endsWith("\"ref\":\"~\"}");
  }

  @Test
  void testUriWithDoublePercent() {
    // given
    var uriString = "file:/C%3A/git/aaa/aaaaa6%20(copy)/bit_user_functions/KPI%20ААА%20aaaaaaaa%2C%20%%20(более%2060%20дней)%2C%20руб.bsl";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri).hasScheme("file");
    assertThat(uri.getPath()).contains("% ");
    assertThat(uri.getPath()).endsWith(".bsl");
  }

  @Test
  void testUriObjectWithPercent() {
    // given
    var file = new File("/git/aaa/KPI ААА % руб.bsl");
    var uriFromFile = file.toURI();

    // when
    var uri = Absolute.uri(uriFromFile);

    // then
    assertThat(uri).hasScheme("file");
    assertThat(uri.getPath()).contains("% ");
    assertThat(uri.getPath()).endsWith(".bsl");
  }

  @Test
  void testUriFromUriWithBrackets() {
    // given
    var file = new File("/git/[folder]/test[1].bsl");
    var uriFromFile = file.toURI();

    // when
    var uri = Absolute.uri(uriFromFile);

    // then
    assertThat(uri).hasScheme("file");
    assertThat(uri.toString()).doesNotContain("[");
    assertThat(uri.toString()).doesNotContain("]");
    assertThat(uri.getPath()).contains("[folder]");
    assertThat(uri.getPath()).endsWith("test[1].bsl");
  }

  @Test
  void testUriFromFileWithBrackets() {
    // given
    var file = new File("/git/[folder]/test[1].bsl");

    // when
    var uri = Absolute.uri(file);

    // then
    assertThat(uri).hasScheme("file");
    assertThat(uri.toString()).doesNotContain("[");
    assertThat(uri.toString()).doesNotContain("]");
    assertThat(uri.getPath()).contains("[folder]");
    assertThat(uri.getPath()).endsWith("test[1].bsl");
  }

  @Test
  void testPathFromStringWithBrackets() {
    // given
    var pathString = "/git/[folder]/test[1].bsl";

    // when
    var path = Absolute.path(pathString);

    // then
    assertThat(path.toString()).contains("[folder]");
    assertThat(path.toString()).endsWith("test[1].bsl");
  }

  @Test
  void testPathFromUriWithBrackets() {
    // given
    var file = new File("/git/[folder]/test[1].bsl");
    var uriFromFile = file.toURI();

    // when
    var path = Absolute.path(uriFromFile);

    // then
    assertThat(path.toString()).contains("[folder]");
    assertThat(path.toString()).endsWith("test[1].bsl");
  }

  @Test
  void testPathFromPathWithBrackets() {
    // given
    var pathFromString = java.nio.file.Path.of("/git/[folder]/test[1].bsl");

    // when
    var path = Absolute.path(pathFromString);

    // then
    assertThat(path.toString()).contains("[folder]");
    assertThat(path.toString()).endsWith("test[1].bsl");
  }

  @Test
  void testPathFromFileWithBrackets() {
    // given
    var file = new File("/git/[folder]/test[1].bsl");

    // when
    var path = Absolute.path(file);

    // then
    assertThat(path.toString()).contains("[folder]");
    assertThat(path.toString()).endsWith("test[1].bsl");
  }

  @Test
  void testFileUriWithFragment() {
    // given
    var baseUri = Absolute.uri(new File("/fake.bsl"));
    var expectedUri = URI.create(baseUri + "#1");

    // when
    var uriFromString = Absolute.uri(baseUri + "#1");
    var uriFromUri = Absolute.uri(expectedUri);

    // then
    assertThat(uriFromString)
      .isEqualTo(expectedUri)
      .hasScheme("file")
      .hasNoQuery()
      .hasFragment("1");
    assertThat(uriFromUri).isEqualTo(expectedUri);
    assertThat(Absolute.uri(uriFromString)).isEqualTo(expectedUri);
    assertThat(Absolute.uri(uriFromString.toString())).isEqualTo(expectedUri);
  }

  @Test
  void testFileUriWithQueryAndFragment() {
    // given
    var baseUri = Absolute.uri(new File("/fake.bsl"));
    var queryOnlyExpected = URI.create(baseUri + "?ver=1&mode=diff");
    var queryAndFragmentExpected = URI.create(baseUri + "?ver=1&mode=diff#section-2");

    // when
    var queryOnlyFromString = Absolute.uri(baseUri + "?ver=1&mode=diff");
    var queryOnlyFromUri = Absolute.uri(queryOnlyExpected);
    var bothFromString = Absolute.uri(baseUri + "?ver=1&mode=diff#section-2");
    var bothFromUri = Absolute.uri(queryAndFragmentExpected);

    // then
    assertThat(queryOnlyFromString)
      .isEqualTo(queryOnlyExpected)
      .hasQuery("ver=1&mode=diff")
      .hasNoFragment();
    assertThat(queryOnlyFromUri).isEqualTo(queryOnlyExpected);
    assertThat(bothFromString)
      .isEqualTo(queryAndFragmentExpected)
      .hasQuery("ver=1&mode=diff")
      .hasFragment("section-2");
    assertThat(bothFromUri).isEqualTo(queryAndFragmentExpected);
    assertThat(Absolute.uri(bothFromString)).isEqualTo(queryAndFragmentExpected);
    assertThat(Absolute.uri(bothFromString.toString())).isEqualTo(queryAndFragmentExpected);
  }

  @Test
  void testFileUriWithEncodedHashInPathAndFragment() {
    // given
    var file = new File("/git/foo#bar.bsl");
    var baseUri = Absolute.uri(file);

    // when
    var plainFromString = Absolute.uri(baseUri.toString());
    var withFragmentFromString = Absolute.uri(baseUri + "#1");
    var withFragmentFromUri = Absolute.uri(URI.create(baseUri + "#1"));

    // then
    assertThat(plainFromString.getPath()).endsWith("foo#bar.bsl");
    assertThat(plainFromString).hasNoFragment();
    assertThat(withFragmentFromString.getPath()).endsWith("foo#bar.bsl");
    assertThat(withFragmentFromString.getRawPath()).endsWith("foo%23bar.bsl");
    assertThat(withFragmentFromString).hasFragment("1");
    assertThat(withFragmentFromUri).isEqualTo(withFragmentFromString);
  }

  @Test
  void testFileUriWithUnsafeCharactersInQueryAndFragment() {
    // given
    var baseUri = Absolute.uri(new File("/fake.bsl"));
    var uriString = baseUri + "?q=a+b&c=100%&n=тест#L 10[1]";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri)
      .hasScheme("file")
      .hasQuery("q=a+b&c=100%&n=тест")
      .hasFragment("L 10[1]");
    assertThat(uri.getRawQuery()).isEqualTo("q=a+b&c=100%25&n=%D1%82%D0%B5%D1%81%D1%82");
    assertThat(uri.getRawFragment()).isEqualTo("L%2010%5B1%5D");
    assertThat(Absolute.uri(uri)).isEqualTo(uri);
    assertThat(Absolute.uri(uri.toString())).isEqualTo(uri);
  }

  @Test
  void testUncFileUriWithQueryAndFragment() {
    // given
    var uriString = "file://server:1234/c%24/fake.bsl?ver=1#frag";

    // when
    var fromString = Absolute.uri(uriString);
    var fromUri = Absolute.uri(URI.create(uriString));

    // then
    assertThat(fromString)
      .hasScheme("file")
      .hasHost("server")
      .hasPort(1234)
      .hasQuery("ver=1")
      .hasFragment("frag");
    assertThat(fromString.getPath())
      .endsWith("fake.bsl")
      .contains("$");
    assertThat(fromUri).isEqualTo(fromString);
  }

  @Test
  void testNotebookCellUrisPreserveDistinctFragments() {
    // given
    var cell1String = "vscode-notebook-cell:/git/notebook.ipynb#ch0000001";
    var cell2String = "vscode-notebook-cell:/git/notebook.ipynb#ch0000002";

    // when
    var cell1 = Absolute.uri(cell1String);
    var cell2 = Absolute.uri(cell2String);

    // then
    assertThat(cell1)
      .hasScheme("vscode-notebook-cell")
      .hasFragment("ch0000001")
      .isNotEqualTo(cell2);
    assertThat(cell2)
      .hasScheme("vscode-notebook-cell")
      .hasFragment("ch0000002");
    assertThat(Absolute.uri(cell1)).isEqualTo(cell1);
    assertThat(Absolute.uri(cell2)).isEqualTo(cell2);
  }

  @Test
  void testUntitledUriWithFragment() {
    // given
    var uriString = "untitled:Untitled-1#1";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri)
      .hasScheme("untitled")
      .hasFragment("1");
    assertThat(Absolute.uri(uri)).isEqualTo(uri);
  }

  @Test
  void testGitLensUriWithFragmentPreservesQueryInPath() {
    // given
    var uriString = "gitlens://d5ff5b3/d%3A/git/repo/src/cf/Documents/Some/Ext/ObjectModule.bsl?%7B%22path%22%3A%22%2Fd%3A%2Fgit%2Frepo%2Fsrc%2Fcf%2FDocuments%2FSome%2FExt%2FObjectModule.bsl%22%2C%22ref%22%3A%22d5ff5b3c52bdd1f26f838944ec99f62346d2771b%22%2C%22repoPath%22%3A%22d%3A%2Fgit%2Frepo%22%7D#L10";

    // when
    var uri = Absolute.uri(uriString);

    // then
    assertThat(uri.getPath()).endsWith("\"repoPath\":\"d:/git/repo\"}");
    assertThat(uri).hasFragment("L10");
    assertThat(Absolute.uri(uri)).isEqualTo(uri);
  }

  @Test
  void testPathFromUriWithFragmentThrowsIllegalArgumentException() {
    // given
    var baseUri = Absolute.uri(new File("/fake.bsl"));
    var fragmentUri = URI.create(baseUri + "#1");

    // when / then
    assertThatThrownBy(() -> Absolute.path(fragmentUri))
      .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  @DisabledOnOs(OS.WINDOWS)
  void testFileUriWithDoubleLeadingSlashPreservesEmptyAuthority() {
    // given
    var normalString = "file:///tmp/a";
    var normalUri = URI.create(normalString);
    var doubleSlashString = "file:////tmp/a";
    var doubleSlashUri = URI.create(doubleSlashString);
    var doubleSlashWithFragmentString = "file:////tmp/a#1";
    var doubleSlashWithFragmentUri = URI.create(doubleSlashWithFragmentString);

    // when
    var normalFromString = Absolute.uri(normalString);
    var normalFromUri = Absolute.uri(normalUri);
    var doubleSlashFromString = Absolute.uri(doubleSlashString);
    var doubleSlashFromUri = Absolute.uri(doubleSlashUri);
    var doubleSlashFragmentFromString = Absolute.uri(doubleSlashWithFragmentString);
    var doubleSlashFragmentFromUri = Absolute.uri(doubleSlashWithFragmentUri);

    // then
    assertThat(normalFromUri).isEqualTo(normalFromString);
    assertThat(doubleSlashFromUri).isEqualTo(doubleSlashFromString).isEqualTo(normalFromString);
    assertThat(doubleSlashFragmentFromUri)
      .isEqualTo(doubleSlashFragmentFromString)
      .hasFragment("1");
    assertThat(Absolute.path(doubleSlashUri)).isEqualTo(Absolute.path(normalFromString));
    assertThat(Absolute.uri(URI.create("file:////"))).isEqualTo(Absolute.uri("file:////"));
  }

  @Test
  void testFileUriWithFourSlashesPreservesEmptyAuthorityInUriOverload() {
    // when / then — file://// не должна собираться в невалидный file://
    assertThat(Absolute.uri(URI.create("file:////")))
      .isEqualTo(Absolute.uri(new File("/")));
  }

  @Test
  void testOpaqueFileUriThrowsIllegalArgumentExceptionInBothOverloads() {
    // given
    var opaqueString = "file:relative.bsl#1";
    var opaqueUri = URI.create(opaqueString);

    // when / then
    assertThatThrownBy(() -> Absolute.uri(opaqueString))
      .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> Absolute.uri(opaqueUri))
      .isInstanceOf(IllegalArgumentException.class);
  }
}