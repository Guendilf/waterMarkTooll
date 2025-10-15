import os
from fontTools.ttLib import TTFont
import pandas as pd

# Pfad zur TTF-Datei
font_dir = "C:/Windows/Fonts/"
font_dir2 = "C:/Users/UserName/AppData/Local/Microsoft/Windows/Fonts"

usedUnicodes = [
    0x2010, 0x037e, 0x216d, 0x216e, 0x212a, 0x216c,
    0x216f, 0x2164, 0x2169, 0x217d, 0x217e, 0x2170,
    0x0458, 0x217c, 0x2174, 0x2179, 0x0020, 0x2000,
    0x2004, 0x2005, 0x2008, 0x2009, 0x202f, 0x205f
]

# Erstelle Spaltennamen: "U+2010 '-'" 
columns = [f"U+{code:04X} '{chr(code)}'" for code in usedUnicodes]
# DataFrame initialisieren
df = pd.DataFrame(columns=columns)

"""
# 'cmap' enthält die Zuordnung von Unicode-Codepoints zu Glyphennamen
for filename in os.listdir(font_dir):
    if filename.lower().endswith(".ttf"):
        font_path = os.path.join(font_dir, filename)
        
        try:
            font = TTFont(font_path)
            allUnicodes = []
            for table in font['cmap'].tables:
                if table.isUnicode():
                    #print(f"PlatformID={table.platformID}, EncodingID={table.platEncID}")
                    for codepoint, name in table.cmap.items():
                        #print(f"U+{codepoint:04X} {chr(codepoint)} -> {name}")
                        allUnicodes.append(f"U+{codepoint:04X}")
            print(f"font: {filename}")
            missing_result = [f"U+{code:04X}" for code in usedUnicodes
                  if f"U+{code:04X}" not in allUnicodes]
            print(missing_result)
        except Exception as e:
            print(f"Fehler beim Laden von {filename}: {e}")
"""
allFonts = []
for filename in os.listdir(font_dir):
    if filename.lower().endswith(".ttf"):
        font_path = os.path.join(font_dir, filename)
        try:
            font = TTFont(font_path)
            allUnicodes = set()
            for table in font['cmap'].tables:
                if table.isUnicode():
                    allUnicodes.update(table.cmap.keys())

            clean_name = os.path.splitext(filename)[0].capitalize()
            if clean_name in allFonts:
                continue
            else:
                allFonts.append(clean_name)
            # Prüfe, ob jedes usedUnicode in der Font ist
            row = {}
            for code in usedUnicodes:
                row[f"U+{code:04X} '{chr(code)}'"] = "✔" if code in allUnicodes else "x"
            
            df.loc[clean_name] = row

        except Exception as e:
            print(f"Fehler beim Laden von {filename}: {e}")
            
for filename in os.listdir(font_dir2):
    if "lobster" in filename.lower():
        pass
    if filename.lower().endswith(".ttf"):
        font_path = os.path.join(font_dir2, filename)
        try:
            font = TTFont(font_path)
            allUnicodes = set()
            for table in font['cmap'].tables:
                if table.isUnicode():
                    allUnicodes.update(table.cmap.keys())

            clean_name = os.path.splitext(filename)[0].capitalize()
            if clean_name in allFonts:
                print(f"skip {clean_name}")
                continue
            else:
                allFonts.append(clean_name)
            # Prüfe, ob jedes usedUnicode in der Font ist
            row = {}
            for code in usedUnicodes:
                row[f"U+{code:04X} '{chr(code)}'"] = "✔" if code in allUnicodes else "x"
            
            df.loc[f"custom: {clean_name}"] = row

        except Exception as e:
            print(f"Fehler beim Laden von {filename}: {e}")

# Tabelle anzeigen
print(df)

# Tabelle als CSV speichern
df.to_csv("E:/Workspace Java/wasser/src/jvmMain/kotlin/org/benchmark/font_unicode_coverage.csv", encoding="utf-8-sig")
            
def check_unicode_presence(codes, available):
    results = {}
    for code in codes:
        hex_code = f"U+{code:04X}"  # Format wie "U+2010"
        results[hex_code] = hex_code in available
    return results

# Anwendung
#result = check_unicode_presence(usedUnicodes, allUnicodes)
#print(result)



