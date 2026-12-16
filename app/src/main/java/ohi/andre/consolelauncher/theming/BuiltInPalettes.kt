package ohi.andre.consolelauncher.theming

/**
 * The bundled palettes. Interface colours come from scrollwerk: the first ten of its palettes are Noctalia's
 * (src/theme/builtin_palettes.cpp, MIT License, Copyright (c) 2026 noctalia-dev), the rest are mapped by hand from
 * each scheme's published colours. The sixteen ANSI colours are each scheme's published terminal colours; where a
 * scheme has none for a mode, [AnsiColors.derive] makes them from its interface colours.
 *
 * `colors(background, foreground, surface, muted, outline, primary, secondary, tertiary, error)`
 */
internal object BuiltInPalettes {
    val all: List<NamedPalette> = listOf(
        NamedPalette(
            "Ayu", font = "DM Mono",
            dark = colors("0B0E14", "D1D1C7", "1E222A", "8E959E", "565B66", "E6B450", "AAD94C", "39BAE6", "D95757",
                ansi = "11151C EA6C73 7FD962 F9AF4F 53BDFA CDA1FA 90E1C6 C7C7C7 686868 F07178 AAD94C FFB454 59C2FF D2A6FF 95E6CB FFFFFF"),
            light = colors("F8F9FA", "42474C", "E4E6E9", "6E757C", "8A9199", "FF8F40", "86B300", "55B4D4", "E65050",
                ansi = "000000 EA6C6D 6CBF43 ECA944 3199E1 9E75C7 46BA94 BABABA 686868 F07171 86B300 F2AE49 399EE6 A37ACC 4CBF99 D1D1D1"),
        ),
        NamedPalette(
            "Catppuccin", font = "JetBrains Mono",
            dark = colors("1E1E2E", "CDD6F4", "313244", "A3B4EB", "4C4F69", "CBA6F7", "FAB387", "94E2D5", "F38BA8",
                ansi = "45475A F38BA8 A6E3A1 F9E2AF 89B4FA F5C2E7 94E2D5 BAC2DE 585B70 F38BA8 A6E3A1 F9E2AF 89B4FA F5C2E7 94E2D5 A6ADC8"),
            light = colors("EFF1F5", "4C4F69", "CCD0DA", "6C6F85", "A5ADCB", "8839EF", "FE640B", "40A02B", "D20F39",
                ansi = "5C5F77 D20F39 40A02B DF8E1D 1E66F5 EA76CB 179299 ACB0BE 6C6F85 D20F39 40A02B DF8E1D 1E66F5 EA76CB 179299 BCC0CC"),
        ),
        NamedPalette(
            "Dracula", font = "Fira Code",
            dark = colors("282A36", "F8F8F2", "44475A", "D6D8E0", "5A5E77", "BD93F9", "FF79C6", "8BE9FD", "FF5555",
                ansi = "21222C FF5555 50FA7B F1FA8C BD93F9 FF79C6 8BE9FD F8F8F2 6272A4 FF6E6E 69FF94 FFFFA5 D6ACFF FF92DF A4FFFF FFFFFF"),
            light = colors("F8F8F2", "282A36", "E6E6EA", "44475A", "CACAD3", "8332F4", "FF1399", "0398B9", "FF5555"),
        ),
        NamedPalette(
            "Eldritch", font = "Space Mono",
            dark = colors("212337", "EBFAFA", "292E42", "ABB4DA", "3B4261", "37F499", "04D1F9", "A48CF2", "F16C75",
                ansi = "21222C F9515D 37F499 E9F941 9071F4 F265B5 04D1F9 EBFAFA 7081D0 F16C75 69F8B3 F1FC79 A48CF2 FD92CE 66E4FD FFFFFF"),
            light = colors("F0F3F4", "1E2029", "D5D9DB", "1E2029", "C9CBCD", "FB5BB6", "0AD6FF", "8A69F7", "FB5B66"),
        ),
        NamedPalette(
            "Everforest", font = "Cascadia Code",
            dark = colors("2D353B", "D3C6AA", "343F44", "9DA9A0", "475258", "A7C080", "DBBC7F", "83C092", "E67E80",
                ansi = "475258 E67E80 A7C080 DBBC7F 7FBBB3 D699B6 83C092 D3C6AA 859289 E67E80 A7C080 DBBC7F 7FBBB3 D699B6 83C092 E4DABF"),
            light = colors("FDF6E3", "5C6A72", "F4F0D9", "829181", "E0DCC7", "8DA101", "DFA000", "35A77C", "F85552",
                ansi = "5C6A72 F85552 8DA101 DFA000 3A94C5 DF69BA 35A77C DFDDC8 829181 F85552 8DA101 DFA000 3A94C5 DF69BA 35A77C EFEBD4"),
        ),
        NamedPalette(
            "Gruvbox", font = "JetBrains Mono",
            dark = colors("282828", "FBF1C7", "3C3836", "EBDBB2", "57514E", "B8BB26", "FABD2F", "83A598", "FB4934",
                ansi = "282828 CC241D 98971A D79921 458588 B16286 689D6A A89984 928374 FB4934 B8BB26 FABD2F 83A598 D3869B 8EC07C EBDBB2"),
            light = colors("FBF1C7", "3C3836", "EBDBB2", "7C6F64", "BDAE93", "98971A", "D79921", "458588", "CC241D",
                ansi = "FBF1C7 CC241D 98971A D79921 458588 B16286 689D6A 7C6F64 928374 9D0006 79740E B57614 076678 8F3F71 427B58 3C3836"),
        ),
        NamedPalette(
            "Kanagawa", font = "M PLUS 1 Code",
            dark = colors("1F1F28", "C8C093", "2A2A37", "717C7C", "363646", "76946A", "C0A36E", "7E9CD8", "C34043",
                ansi = "16161D C34043 76946A C0A36E 7E9CD8 957FB8 6A9589 C8C093 727169 E82424 98BB6C E6C384 7FB4CA 938AA9 7AA89F DCD7BA"),
            light = colors("F2ECBC", "545464", "E5DDB0", "8A8980", "CFC49C", "6F894E", "77713F", "4D699B", "C84053",
                ansi = "1F1F28 C84053 6F894E 77713F 4D699B B35B79 597B75 545464 8A8980 D7474B 6E915F 836F4A 6693BF 624C83 5E857A 43436C"),
        ),
        NamedPalette(
            "Monokai Pro", font = "Inconsolata",
            dark = colors("2D2A2E", "FCFCFA", "403E41", "939293", "5B595C", "FFD866", "AB9DF2", "A9DC76", "FF6188",
                ansi = "403E41 FF6188 A9DC76 FFD866 FC9867 AB9DF2 78DCE8 FCFCFA 727072 FF6188 A9DC76 FFD866 FC9867 AB9DF2 78DCE8 FCFCFA"),
            light = colors("FAF4F2", "29242A", "EDE7E5", "706B6E", "D3CDCC", "CC7A0A", "7058BE", "269D69", "E14775"),
        ),
        NamedPalette(
            "Noctalia", font = "Geist Mono",
            dark = colors("070722", "F3EDF7", "11112D", "7C80B4", "21215F", "FFF59B", "A9AEFE", "9BFECE", "FD4663"),
            light = colors("E6E8FA", "0E0E43", "EFF0FF", "4B55C8", "8288FC", "5D65F5", "8E93D8", "0E0E43", "FD4663"),
        ),
        NamedPalette(
            "Nord", font = "Red Hat Mono",
            dark = colors("2E3440", "ECEFF4", "3B4252", "D8DEE9", "505A70", "8FBCBB", "88C0D0", "5E81AC", "BF616A",
                ansi = "3B4252 BF616A A3BE8C EBCB8B 81A1C1 B48EAD 88C0D0 E5E9F0 4C566A BF616A A3BE8C EBCB8B 81A1C1 B48EAD 8FBCBB ECEFF4"),
            light = colors("ECEFF4", "2E3440", "E5E9F0", "4C566A", "C5CEDD", "5E81AC", "64ADC2", "6FA9A8", "BF616A"),
        ),
        NamedPalette(
            "One", font = "Fira Code",
            dark = colors("282C34", "ABB2BF", "31353F", "7F848E", "3E4451", "61AFEF", "C678DD", "98C379", "E06C75",
                ansi = "3F4451 E06C75 98C379 E5C07B 61AFEF C678DD 56B6C2 ABB2BF 5C6370 E06C75 98C379 E5C07B 61AFEF C678DD 56B6C2 FFFFFF"),
            light = colors("FAFAFA", "383A42", "EAEAEB", "696C77", "DBDBDC", "4078F2", "A626A4", "50A14F", "E45649",
                ansi = "383A42 E45649 50A14F C18401 4078F2 A626A4 0184BC A0A1A7 4F525E E06C75 98C379 E5C07B 61AFEF C678DD 56B6C2 FFFFFF"),
        ),
        NamedPalette(
            "Oxocarbon", font = "IBM Plex Mono",
            dark = colors("161616", "F2F4F8", "262626", "A2A9B0", "393939", "78A9FF", "FF7EB6", "3DDBD9", "FA4D56",
                ansi = "262626 FA4D56 42BE65 F1C21B 78A9FF BE95FF 3DDBD9 DDE1E6 525252 FF7EB6 6FDC8C FDDC69 A6C8FF D4BBFF 9EF0F0 FFFFFF"),
            light = colors("FFFFFF", "161616", "F2F4F8", "525252", "DDE1E6", "0F62FE", "EE5396", "007D79", "DA1E28",
                ansi = "161616 DA1E28 198038 B28600 0F62FE 8A3FFC 007D79 8D8D8D 525252 FA4D56 24A148 D2A106 4589FF A56EFF 009D9A C6C6C6"),
        ),
        NamedPalette(
            "Rosé Pine", font = "Victor Mono",
            dark = colors("191724", "E0DEF4", "26233A", "908CAA", "403D52", "EBBCBA", "9CCFD8", "31748F", "EB6F92",
                ansi = "26233A EB6F92 31748F F6C177 9CCFD8 C4A7E7 EBBCBA E0DEF4 6E6A86 EB6F92 31748F F6C177 9CCFD8 C4A7E7 EBBCBA E0DEF4"),
            light = colors("FFFAF3", "575279", "F2E9E1", "797593", "DFDAD9", "D7827E", "56949F", "286983", "B4637A",
                ansi = "F2E9E1 B4637A 286983 EA9D34 56949F 907AA9 D7827E 575279 9893A5 B4637A 286983 EA9D34 56949F 907AA9 D7827E 575279"),
        ),
        NamedPalette(
            "Solarized", font = "Source Code Pro",
            dark = colors("002B36", "93A1A1", "073642", "657B83", "0E4553", "268BD2", "2AA198", "B58900", "DC322F",
                ansi = "073642 DC322F 859900 B58900 268BD2 D33682 2AA198 EEE8D5 002B36 CB4B16 586E75 657B83 839496 6C71C4 93A1A1 FDF6E3"),
            light = colors("FDF6E3", "586E75", "EEE8D5", "657B83", "DDD6C1", "268BD2", "2AA198", "CB4B16", "DC322F",
                ansi = "073642 DC322F 859900 B58900 268BD2 D33682 2AA198 EEE8D5 002B36 CB4B16 586E75 657B83 839496 6C71C4 93A1A1 FDF6E3"),
        ),
        NamedPalette(
            "Synthwave '84", font = "Share Tech Mono",
            dark = colors("262335", "F4EEFF", "34294F", "848BBD", "495495", "FF7EDB", "36F9F6", "FEDE5D", "FE4450",
                ansi = "34294F FE4450 72F1B8 FEDE5D 2EE2FA FF7EDB 03EDF9 FFFFFF 614D85 FE4450 72F1B8 FEDE5D 2EE2FA FF7EDB 03EDF9 FFFFFF"),
            light = colors("FBF5FF", "2A2139", "EFE4FA", "6B5F88", "D9CCEB", "D61F8C", "0A9396", "B7791F", "D7263D"),
        ),
        NamedPalette(
            "Tokyo-Night", font = "VT323",
            dark = colors("1A1B26", "C0CAF5", "24283B", "9AA5CE", "353D57", "7AA2F7", "BB9AF7", "9ECE6A", "F7768E",
                ansi = "15161E F7768E 9ECE6A E0AF68 7AA2F7 BB9AF7 7DCFFF A9B1D6 414868 F7768E 9ECE6A E0AF68 7AA2F7 BB9AF7 7DCFFF C0CAF5"),
            light = colors("E1E2E7", "3760BF", "D0D5E3", "6172B0", "B4B5B9", "2E7DE9", "9854F1", "587539", "F52A65",
                ansi = "B4B5B9 F52A65 587539 8C6C3E 2E7DE9 9854F1 007197 6172B0 A1A6C5 F52A65 587539 8C6C3E 2E7DE9 9854F1 007197 3760BF"),
        ),
        // Colour schemes this launcher shipped before it had palettes.
        NamedPalette(
            "Campbell", font = "Cascadia Code",
            dark = terminal("000000", "FFFFFF", ansi = "0C0C0C C50F1F 13A10E C19C00 0037DA 881798 3A96DD CCCCCC 767676 E74856 16C60C F9F1A5 3B78FF B4009E 61D6D6 F2F2F2"),
            light = null,
        ),
        NamedPalette(
            "Gruvbox Material Hard", font = "JetBrains Mono",
            dark = terminal("1D2021", "D4BE98", ansi = "665C54 EA6962 A9B665 D8A657 7DAEA3 D3869B 89B482 D4BE98 928374 EA6962 A9B665 D8A657 7DAEA3 D3869B 89B482 D4BE98"),
            light = terminal("F9F5D7", "654735", ansi = "504945 C14A4A 6C782E B47109 45707A 945E80 4C7A5D D4BE98 504945 C14A4A 6C782E B47109 45707A 945E80 4C7A5D D4BE98"),
        ),
        NamedPalette(
            "Gruvbox Material Medium", font = "JetBrains Mono",
            dark = terminal("282828", "D4BE98", ansi = "665C54 EA6962 A9B665 D8A657 7DAEA3 D3869B 89B482 D4BE98 928374 EA6962 A9B665 D8A657 7DAEA3 D3869B 89B482 D4BE98"),
            light = terminal("FBF1C7", "654735", ansi = "504945 C14A4A 6C782E B47109 45707A 945E80 4C7A5D D4BE98 504945 C14A4A 6C782E B47109 45707A 945E80 4C7A5D D4BE98"),
        ),
        NamedPalette(
            "Gruvbox Material Soft", font = "JetBrains Mono",
            dark = terminal("32302F", "D4BE98", ansi = "665C54 EA6962 A9B665 D8A657 7DAEA3 D3869B 89B482 D4BE98 928374 EA6962 A9B665 D8A657 7DAEA3 D3869B 89B482 D4BE98"),
            light = terminal("F2E5BC", "654735", ansi = "504945 C14A4A 6C782E B47109 45707A 945E80 4C7A5D D4BE98 504945 C14A4A 6C782E B47109 45707A 945E80 4C7A5D D4BE98"),
        ),
        NamedPalette(
            "Monokai Night", font = "Inconsolata",
            dark = terminal("1F1F1F", "F8F8F8", ansi = "1F1F1F F92672 A6E22E E6DB74 6699DF AE81FF E69F66 F8F8F2 75715E F92672 A6E22E E6DB74 66D9EF AE81FF E69F66 F8F8F2"),
            light = null,
        ),
    ).sortedBy { it.name.lowercase() }

    private fun colors(
        background: String, foreground: String, surface: String, muted: String, outline: String,
        primary: String, secondary: String, tertiary: String, error: String, ansi: String? = null,
    ): TerminalColors {
        fun c(hex: String) = Argb.opaque(hex)
        return TerminalColors.of(
            background = c(background), foreground = c(foreground), surface = c(surface), muted = c(muted), outline = c(outline),
            primary = c(primary), secondary = c(secondary), tertiary = c(tertiary), error = c(error), ansi = ansi?.let(::ansi),
        )
    }

    /** A plain terminal scheme: background, foreground and the sixteen colours; the rest follows from those. */
    private fun terminal(background: String, foreground: String, ansi: String) =
        TerminalColors.fromAnsi(Argb.opaque(background), Argb.opaque(foreground), ansi(ansi))

    private fun ansi(list: String): List<Int> = list.split(' ').map(Argb::opaque)
}
