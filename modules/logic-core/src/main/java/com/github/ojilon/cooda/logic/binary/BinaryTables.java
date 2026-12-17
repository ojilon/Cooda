/*
 * This file is part of Cooda (formerly CodeOps Studio).
 * Original CodeOps Studio: https://github.com/euptron/CodeOps-Studio
 * Copyright (C) 2024-2026 Etido Peter / ojilon contributors
 *
 * Forked and modernised by ojilon (https://github.com/ojilon/Cooda).
 *
 * Data tables for binary/text file classification.
 *
 * <p>Moved verbatim from {@code BinaryFileChecker} (app module) so the
 * classifier can live in the pure-JVM {@code :modules:logic-core} module.
 *
 * <p><b>Fix applied while moving:</b> every entry of
 * {@link #TEXT_FILE_EXTENSIONS} used to be prefixed with {@code "msg_"}
 * (apparently an IDE string-resource prefix slipped into the table), so
 * {@code isTextExtension()} could never match anything. The prefix is
 * stripped here; the extension list itself is unchanged.
 */
package com.github.ojilon.cooda.logic.binary;

import java.util.Locale;

public final class BinaryTables {

    private BinaryTables() {
        // utility class
    }

    /** File magic numbers (hex, space separated) used to identify common binary formats. */
    public static final String[] FILE_MAGIC_NUMBERS = {
        // IMAGE FILES
        "FF D8 FF E0", // .jpg
        "89 50 4E 47", // .png
        "52 49 46 46", // .webp
        "47 49 46 38 39 61", // .gif (GIF89a)
        "47 49 46 38 37 61", // .gif (GIF87a)
        "42 4D", // .bmp
        "53 49 4D 50 4C 45", // .fits
        "47 4B 53 4D", // .gks
        "01 DA", // .rgb
        "F1 00 40 BB", // .itc
        "49 49 4E 31", // .nif
        "56 49 45 57", // .pm
        "25 21", // .[e]ps
        "59 A6 6A 95", // .ras
        "4D 4D 00 2A", // .tif
        "49 49 2A 00", // .tif
        "67 69 6D 70 20 78 63 66 20 76", // .xcf
        "23 46 49 47", // .fig
        "2F 2A 20 58 50 4D 20 2A 2F", // .xpm
        // VIDEO FILES
        "00 00 00 1C", // .mp3
        "1A 45 DF A3", // .mkv
        // AUDIO FILES
        "23 21 41 4D", // .amr
        "FF FB E4 64", // .mp3
        // Compressed files
        "1F 8B", // .gz
        "1F 8B 08", // .gzip
        "1F 9B", // .Z
        "45 5A", // .bz
        "42 5A", // .bzip2
        "42 5A 68", // .bzip2
        "50 4B 03 04", // .zip, .apk(s), .jar
        "50 4B 05 06", // .zip
        "50 4B 07 08", // .zip
        // Archive files
        "37 7A BC AF", // .7z
        "75 73 74 61", // .tar
        "75 73 74 61 72", // .tar (POSIX)
        // COMPILED FILES
        "64 65 78 0A", // .dex
        "03 00 08 00", // .xml (Compiled)
        "CA FE BA BE", // bin
        "00 00 00 3A", // bin
        // OTHER FILES
        "77 4F 46 46", // .woff
        "00 01 00 00", // .ttf
        "77 4F 46 32", // .woff2
        "9F 4E 00 00", // .eot
        "4F 54 54 4F", // .otf
        "7F 45 4C 46", // .so
        "30 82 0A A8", // .keystore
        "25 50 44 46", // .pdf
        "CA FE BA BE", // Compiled Java class files (bytecode) and Mach-O binaries
        "CA FE D0 0D", // CAFEBABE. When compressed with Pack200 the bytes
        "43 57 53 01", // .swf (Flash)
        "38 42 50 53", //  .8bps(Photoshop)
        "7F 45 4C 46", // .elf (Linux Executable)
        "4D 5A", // DOS/Windows executable
        "53 74 75 66", // StuffIt compressed data
        "1F 9D 90", // LZH compressed data
        "04 22 4D 18", // LHA compressed data
        "1A 45 DF A3", // Matroska video
        "D0 CF 11 E0", // Microsoft Office files (DOC/XLS/PPT)
        "0A 05 01 01", // Microsoft Office files (DOC/XLS/PPT)
    };

    /** Lower-case file extensions that are treated as binary regardless of content. */
    public static final String[] BINARY_FILE_FORMATS = {
        "3dm",
        "3ds",
        "3g2",
        "3gp",
        "7z",
        "a",
        "aac",
        "adp",
        "afdesign",
        "afphoto",
        "afpub",
        "ai",
        "aif",
        "aiff",
        "alz",
        "ape",
        "apk",
        "appimage",
        "ar",
        "arj",
        "asf",
        "au",
        "avi",
        "bak",
        "baml",
        "bh",
        "bin",
        "bk",
        "bmp",
        "btif",
        "bz2",
        "bzip2",
        "cab",
        "caf",
        "cgm",
        "class",
        "cmx",
        "cpio",
        "cr2",
        "cur",
        "dat",
        "dcm",
        "deb",
        "dex",
        "djvu",
        "dll",
        "dmg",
        "dng",
        "doc",
        "docm",
        "docx",
        "dot",
        "dotm",
        "dra",
        "DS_Store",
        "dsk",
        "dts",
        "dtshd",
        "dvb",
        "dwg",
        "dxf",
        "ecelp4800",
        "ecelp7470",
        "ecelp9600",
        "egg",
        "eol",
        "eot",
        "epub",
        "exe",
        "f4v",
        "fbs",
        "fh",
        "fla",
        "flac",
        "flatpak",
        "fli",
        "flv",
        "fpx",
        "fst",
        "fvt",
        "g3",
        "gh",
        "gif",
        "graffle",
        "gz",
        "gzip",
        "h261",
        "h263",
        "h264",
        "icns",
        "ico",
        "ief",
        "img",
        "ipa",
        "iso",
        "jar",
        "jpeg",
        "jpg",
        "jpgv",
        "jpm",
        "jxr",
        "key",
        "ktx",
        "lha",
        "lib",
        "lvp",
        "lz",
        "lzh",
        "lzma",
        "lzo",
        "m3u",
        "m4a",
        "m4v",
        "mar",
        "mdi",
        "mht",
        "mid",
        "midi",
        "mj2",
        "mka",
        "mkv",
        "mmr",
        "mng",
        "mobi",
        "mov",
        "movie",
        "mp3",
        "mp4",
        "mp4a",
        "mpeg",
        "mpg",
        "mpga",
        "mxu",
        "nef",
        "npx",
        "numbers",
        "nupkg",
        "o",
        "odp",
        "ods",
        "odt",
        "oga",
        "ogg",
        "ogv",
        "otf",
        "ott",
        "pages",
        "pbm",
        "pcx",
        "pdb",
        "pdf",
        "pea",
        "pgm",
        "pic",
        "png",
        "pnm",
        "pot",
        "potm",
        "potx",
        "ppa",
        "ppam",
        "ppm",
        "pps",
        "ppsm",
        "ppsx",
        "ppt",
        "pptm",
        "pptx",
        "psd",
        "pya",
        "pyc",
        "pyo",
        "pyv",
        "qt",
        "rar",
        "ras",
        "raw",
        "resources",
        "rgb",
        "rip",
        "rlc",
        "rmf",
        "rmvb",
        "rpm",
        "rtf",
        "rz",
        "s3m",
        "s7z",
        "scpt",
        "sgi",
        "shar",
        "snap",
        "sil",
        "sketch",
        "slk",
        "smv",
        "snk",
        "so",
        "stl",
        "suo",
        "sub",
        "swf",
        "tar",
        "tbz",
        "tbz2",
        "tga",
        "tgz",
        "thmx",
        "tif",
        "tiff",
        "tlz",
        "ttc",
        "ttf",
        "txz",
        "udf",
        "uvh",
        "uvi",
        "uvm",
        "uvp",
        "uvs",
        "uvu",
        "viv",
        "vob",
        "war",
        "wav",
        "wax",
        "wbmp",
        "wdp",
        "weba",
        "webm",
        "webp",
        "whl",
        "wim",
        "wm",
        "wma",
        "wmv",
        "wmx",
        "woff",
        "woff2",
        "wrm",
        "wvx",
        "xbm",
        "xif",
        "xla",
        "xlam",
        "xls",
        "xlsb",
        "xlsm",
        "xlsx",
        "xlt",
        "xltm",
        "xltx",
        "xm",
        "xmind",
        "xpi",
        "xpm",
        "xwd",
        "xz",
        "z",
        "zip",
        "zipx"
    };

    /**
     * Lower-case file extensions that are treated as plain text (strict policy).
     *
     * <p>The 267 extensions are unchanged from the original table; only the
     * accidental {@code msg_} prefix was removed.
     */
    public static final String[] TEXT_FILE_EXTENSIONS = {
        // === Plain Text & Logs ===
        "txt",
        "text",
        "log",
        "lst",
        "readme",
        "me",
        "nfo",
        "diz",
        "rtf",
        // === Localization & Translation ===
        "po",
        "pot",
        "mo",
        "strings",

        // === Subtitles & Captions ===
        "srt",
        "vtt",
        "ssa",
        "ass",

        // === Markup & Documentation ===
        // Markdown & similar
        "md",
        "markdown",
        "mkd",
        "mkdn",
        "mdown",
        "mdx",
        "rst",
        "adoc",
        "asciidoc",
        "org",
        // TeX/LaTeX & Bibliography
        "tex",
        "ltx",
        "latex",
        "sty",
        "cls",
        "bib",
        // HTML, XML & related
        "html",
        "htm",
        "xhtml",
        "shtml",
        "xml",
        "xsd",
        "xsl",
        "xslt",
        "svg",
        // DITA
        "dita",
        "ditamap",

        // === Configuration & Data Files ===
        "json",
        "json5",
        "jsonc",
        "yaml",
        "yml",
        "toml",
        "ini",
        "cfg",
        "conf",
        "cnf",
        "cf",
        "env",
        "properties",
        "prop",
        "prefs",
        "editorconfig",
        "csv",
        "tsv",
        "psv",
        "sql",
        "db",
        "dbml",
        "plist",
        "mcmeta",
        "eslintignore",
        "prettierrc",
        "jshintrc",
        "babelrc",
        "npmrc",
        "yarnrc",

        // === Scripting & Programming Languages ===
        // -- C / C++ / Arduino
        "c",
        "h",
        "cpp",
        "cc",
        "cxx",
        "hpp",
        "hh",
        "ino",
        // -- Java (source files only; note that msg_class and msg_jar are binary)
        "java",
        // -- JavaScript / ECMAScript
        "js",
        "jsx",
        "mjs",
        "cjs",
        // -- TypeScript
        "ts",
        "tsx",
        // -- Python (and Cython)
        "py",
        "pyw",
        "pyx",
        "pxd",
        // -- Ruby
        "rb",
        "rake",
        "erb",
        // -- PHP
        "php",
        "php3",
        "php4",
        "php5",
        "phtml",
        // -- Fortran
        "f",
        "for",
        "f90",
        "f95",
        "f03",
        // -- D Language
        "d",
        // -- Hardware Description Languages
        "v",
        "vhd",
        "vhdl",
        "sv",
        "svh",
        // -- Nim
        "nim",
        "nimble",
        // -- Ada
        "adb",
        "ads",

        // -- Pascal
        "pas",
        // -- msg_NET languages
        "cs",
        "fs",
        "fsi",
        "fsx",
        "vb",
        "vbs",
        // -- Go, Dart, Swift, Rust, Kotlin, Scala
        "go",
        "dart",
        "swift",
        "rs",
        "kt",
        "kts",
        "scala",
        "sc",
        // -- Ambiguous: Objective‑C vsmsg_ MATLAB (both are text‑based)
        "m",
        "mm",
        // -- Perl
        "pl",
        "pm",
        "t",
        // -- Shell / Batch / Command Scripts
        "sh",
        "bash",
        "zsh",
        "fish",
        "csh",
        "tcsh",
        "bat",
        "cmd",
        "ps1",
        "psm1",
        "psc1",
        // -- Lua, R, Julia
        "lua",
        "r",
        "rmd",
        "jl",
        // -- Haskell
        "hs",
        "lhs",
        // -- Erlang & Elixir
        "erl",
        "hrl",
        "ex",
        "exs",
        // -- Lisp & Scheme
        "lisp",
        "lsp",
        "cl",
        "scm",
        "rkt",
        // -- OCaml & Reason
        "ml",
        "mli",
        "re",
        "rei",
        // -- Assembly & Related
        "asm",
        "s",
        "nasm",
        "ms",
        "agc",
        // -- Other / Niche Languages
        "jsonnet",
        "clj",
        "cljs",
        "cljc",
        "edn",
        "agda",
        "lean",
        "pde",
        "scad",
        "coffee",
        "litcoffee",

        // === Build & Project Files (mostly text‑based configuration) ===
        "sln",
        "csproj",
        "vbproj",
        "proj",
        "xproj",
        "nuspec",
        "props",
        "targets",
        "config",
        "Rproj",
        "cabal",

        // === Infrastructure / DevOps / Scripting Tools ===
        "hcl",
        "tf",
        "tfvars",
        "sls",
        "nix",
        "gradle",
        "groovy",
        "cake",

        // === Web & Stylesheets ===
        "css",
        "scss",
        "less",
        "sass",
        "styl",
        "ejs",
        "hbs",
        "pug",
        "jade",
        "vue",
        "svelte",
        "razor",
        "rhtml",

        // === Template & Macro Files ===
        "tmpl",
        "tpl",
        "mustache",
        "jinja",
        "jinja2",
        "twig",
        "njk",
        "liquid",

        // === Graph/Data Modeling Formats ===
        "dot",
        "gv",
        "gml",
        "gpx",
        "uml",
        "plantuml",
        "puml",
        "pml",

        // === Other Text‑Based Formats ===
        "ps",
        "eps",
        // PostScript formats
        "ics",
        "ical",
        "ifb",
        // iCalendar formats
        "vcf",
        "vcard",
        // vCard formats
        "torrent",
        "magnet",
        "ged",
        // GEDCOM

        // === Scientific & Data Processing Formats ===
        "mat",
        "sci",
        "sce",
        // MATLAB/Scilab (note: "m" is already used above)
        "rdata",
        "rda",
        // R data files
        "gcode",
        "nc",
        // CNC & 3D printing

        // === Miscellaneous ===
        "todo",
        "taskpaper",
        "rem",
        "gp",
        "gnu",
        // Gnuplot scripts
        "dotsettings",
        // Visual Studio settings
        "gitignore",
        "gitattributes",
        "gitmodules",
        "htaccess",
        "htpasswd",

        // === Additional & Niche Formats ===
        "scpt",
        "applescript",
        "osascript",
        // AppleScript
        "xaml",
        // XAML UI definitions
        "umple",
        // Umple model files
        "wxml",
        // WeChat mini‑program XML
        "ftl",
        // FreeMarker templates
        "txl"
        // TXL language files
    };

    /** Case-insensitive membership test against a lower-case table. */
    public static boolean containsIgnoreCase(String[] table, String extension) {
        if (extension == null || extension.isEmpty()) {
            return false;
        }
        String needle = extension.toLowerCase(Locale.ROOT);
        for (String entry : table) {
            if (entry.equals(needle)) {
                return true;
            }
        }
        return false;
    }
}
