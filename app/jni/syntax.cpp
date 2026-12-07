/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 26/10/2026
 */

#include <jni.h>
#include <jni_utils.h>
#include <SyntaxHighlighter.h>
#include <iterator>
#include <map>
#include <set>
#include <string>
#include <utility>
#include <vector>

#define ZLIB_CONST
#include <zlib.h>

#include "bridge.h"

__asm__(
  "  .pushsection .rodata\n"
  "  .global prisma_grammars\n"
  "  .hidden prisma_grammars\n"
  "  .global prisma_grammars_end\n"
  "  .hidden prisma_grammars_end\n"
  "prisma_grammars:\n"
  "  .incbin \"" PRISMA_GRAMMARS "\"\n"
  "prisma_grammars_end:\n"
  "  .popsection\n"
);
extern "C" const char prisma_grammars[];
extern "C" const char prisma_grammars_end[];

// Same as in CodeHighlighter.java
#define STYLE_COLOR_MASK 0xff
#define STYLE_BOLD (1 << 8)
#define STYLE_ITALIC (1 << 9)

// A color is the index in this list + 1, as in CodeHighlighter.java
static const char *const COLORED_TYPES[] = {
  "comment",
  "block-comment",
  "prolog",
  "doctype",
  "cdata",
  "punctuation",
  "property",
  "tag",
  "boolean",
  "number",
  "constant",
  "symbol",
  "deleted",
  "selector",
  "attr-name",
  "string",
  "char",
  "builtin",
  "inserted",
  "operator",
  "entity",
  "url",
  "atrule",
  "attr-value",
  "keyword",
  "function",
  "class-name",
  "annotation"
};

static int getColor (const std::string &type) {
  for (size_t i = 0; i < std::size(COLORED_TYPES); i++) {
    if (type == COLORED_TYPES[i]) {
      return (int) i + 1;
    }
  }
  return 0;
}

static jint getStyle (const Syntax &token, jint parentStyle) {
  jint style = parentStyle;
  int color = getColor(token.type());
  if (color == 0) {
    color = getColor(token.alias());
  }
  if (color != 0) {
    style = (style & ~STYLE_COLOR_MASK) | color;
  }
  if (token.type() == "bold" || token.alias() == "bold") {
    style |= STYLE_BOLD;
  }
  if (token.type() == "italic" || token.alias() == "italic") {
    style |= STYLE_ITALIC;
  }
  return style;
}

static jint getUtf16Length (std::string_view text) {
  jint length = 0;
  for (unsigned char c : text) {
    if ((c & 0xc0) != 0x80) {
      length += c >= 0xf0 ? 2 : 1;
    }
  }
  return length;
}

static void addRanges (
  const TokenList &tokens,
  jint parentStyle,
  jint &offset,
  std::vector<jint> &ranges
) {
  for (const auto &node : tokens) {
    if (node.isSyntax()) {
      const auto &token = static_cast<const Syntax &>(node);
      addRanges(token.children(), getStyle(token, parentStyle), offset, ranges);
    } else {
      const auto &text = static_cast<const Text &>(node);
      jint start = offset;
      offset += getUtf16Length(text.value());
      if (parentStyle == 0 || start == offset) {
        continue;
      }
      size_t count = ranges.size();
      if (count != 0 && ranges[count - 2] == start && ranges[count - 1] == parentStyle) {
        ranges[count - 2] = offset;
      } else {
        ranges.push_back(start);
        ranges.push_back(offset);
        ranges.push_back(parentStyle);
      }
    }
  }
}

static std::string toLowerCase (std::string text) {
  for (char &c : text) {
    if (c >= 'A' && c <= 'Z') {
      c = (char) (c - 'A' + 'a');
    }
  }
  return text;
}

static std::string inflateGrammars () {
  std::string grammars;
  z_stream stream {};
  if (inflateInit(&stream) != Z_OK) {
    return grammars;
  }
  stream.next_in = (const Bytef *) prisma_grammars;
  stream.avail_in = (uInt) (prisma_grammars_end - prisma_grammars);
  char chunk[64 * 1024];
  int result;
  do {
    stream.next_out = (Bytef *) chunk;
    stream.avail_out = sizeof(chunk);
    result = inflate(&stream, Z_NO_FLUSH);
    grammars.append(chunk, sizeof(chunk) - stream.avail_out);
  } while (result == Z_OK);
  inflateEnd(&stream);
  if (result != Z_STREAM_END) {
    grammars.clear();
  }
  return grammars;
}

static const SyntaxHighlighter &getHighlighter () {
  // Grammars are parsed once, by the first thread that needs them
  static const SyntaxHighlighter highlighter {
    inflateGrammars()
  };
  return highlighter;
}

static const std::map<std::string, std::string> &getLanguagesByTitle () {
  // A field cut at its first space keeps only that word, e.g. "Apache" of "Apache Configuration"
  static const std::map<std::string, std::string> languages = [] {
    std::map<std::string, std::string> languages, firstWords;
    std::set<std::string> sharedFirstWords;
    for (const auto &group : getHighlighter().languageGroups()) {
      const std::string title = toLowerCase(group.name);
      languages.emplace(title, group.id);
      const size_t space = title.find(' ');
      if (space != std::string::npos) {
        const auto added = firstWords.emplace(title.substr(0, space), group.id);
        if (!added.second && added.first->second != group.id) {
          sharedFirstWords.insert(added.first->first);
        }
      }
    }
    for (const auto &firstWord : firstWords) {
      if (sharedFirstWords.count(firstWord.first) == 0) {
        languages.emplace(firstWord);
      }
    }
    return languages;
  }();
  return languages;
}

// Names in use besides those of the grammars, and the grammars they name
static const std::pair<const char *, const char *> otherNames[] = {
  {"fif", "fift"},
  {"tl-b", "tlb"}
};

static std::string languageOf (JNIEnv *env, jstring jlanguage) {
  // Names of languages in grammars are in lower case, and entities may have any case
  const std::string field = jni::from_jstring(env, jlanguage);
  const char *spaces = " \t\n\r\f\v";
  const size_t start = field.find_first_not_of(spaces);
  if (start == std::string::npos) {
    return std::string();
  }
  const size_t end = field.find_last_not_of(spaces) + 1;
  const std::string language = toLowerCase(field.substr(start, end - start));
  if (getHighlighter().languageName(language) != language) {
    return language;
  }
  const auto &languagesByTitle = getLanguagesByTitle();
  const auto found = languagesByTitle.find(language);
  if (found != languagesByTitle.end()) {
    return found->second;
  }
  for (const auto &name : otherNames) {
    if (language == name.first) {
      return name.second;
    }
  }
  return language;
}

static std::string grammarOf (const std::string &language) {
  static const std::map<std::string, std::string> grammars = {
    {"delphi", "objectpascal"},
    {"patch", "diff"},
    {"pl/pgsql", "sql"},
    {"postcss", "css"},
    {"raml", "yaml"},
    {"starlark", "python"},
    {"swiftui", "swift"},
    {"tcsh", "bash"},
    {"terraform", "hcl"},
    {"thymeleaf", "html"},
    {"vbscript", "visual-basic"}
  };
  const auto found = grammars.find(language);
  return found != grammars.end() ? found->second : language;
}

JNI_FUNC(jstring, getLanguageName, jstring jlanguage) {
  const std::string language = languageOf(env, jlanguage);
  if (language.empty()) {
    return nullptr;
  }
  // TON's name of it, the grammar's title is "TypeLanguage-Binary"
  if (language == "tlb") {
    return jni::to_jstring(env, "TL-B");
  }
  if (language == "typelanguage" || language == "tl") {
    return jni::to_jstring(env, "TL");
  }
  const std::string name = getHighlighter().languageName(language);
  return name == language ? nullptr : jni::to_jstring(env, name);
}

JNI_FUNC(jintArray, highlightCode, jstring jcode, jstring jlanguage) {
  const std::string code = jni::from_jstring(env, jcode);
  const std::string language = grammarOf(languageOf(env, jlanguage));
  if (code.empty() || language.empty()) {
    return nullptr;
  }

  std::vector<jint> ranges;
  jint offset = 0;
  addRanges(getHighlighter().tokenize(code, language), 0, offset, ranges);
  if (ranges.empty()) {
    return nullptr;
  }

  jintArray result = env->NewIntArray((jsize) ranges.size());
  if (result != nullptr) {
    env->SetIntArrayRegion(result, 0, (jsize) ranges.size(), ranges.data());
  }
  return result;
}

JNI_FUNC(jobjectArray, getCodeLanguages) {
  // The id, the name and the other names separated by commas of each language, one after another
  const std::vector<LanguageGroup> groups = getHighlighter().languageGroups();
  jobjectArray result = env->NewObjectArray(
    (jsize) (groups.size() * 3),
    jni_class::String(env),
    nullptr
  );
  if (result == nullptr) {
    return nullptr;
  }
  jsize index = 0;
  for (const auto &group : groups) {
    std::string aliases;
    for (const auto &alias : group.aliases) {
      if (!aliases.empty()) {
        aliases += ',';
      }
      aliases += alias;
    }
    for (const auto &name : otherNames) {
      if (group.id == name.second) {
        if (!aliases.empty()) {
          aliases += ',';
        }
        aliases += name.first;
      }
    }
    const std::string *values[] = {&group.id, &group.name, &aliases};
    for (const std::string *value : values) {
      jstring jValue = jni::to_jstring(env, *value);
      env->SetObjectArrayElement(result, index++, jValue);
      env->DeleteLocalRef(jValue);
    }
  }
  return result;
}
