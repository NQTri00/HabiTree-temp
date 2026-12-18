"""Native vector/adaptive HabiTree marks from the same tree palettes as the UI."""
import json
from pathlib import Path
from catalog import ROOT

data=json.loads((ROOT/'app/src/debug/assets/bio_reference.json').read_text(encoding='utf-8'))
palettes=data['palettes']
res=ROOT/'app/src/main/res'
for directory in ['drawable','mipmap-anydpi','mipmap-anydpi-v26','values']:(res/directory).mkdir(parents=True,exist_ok=True)
paths='''
    <path android:fillColor="#28FFFFFF" android:pathData="M54,23 A31,31 0 1,1 53.99,23 Z" />
    <path android:fillColor="@android:color/transparent" android:strokeColor="#33FFFFFF" android:strokeWidth="3.2" android:pathData="M54,22 A32,32 0 1,1 53.99,22 Z" />
    <path android:fillColor="@android:color/transparent" android:strokeColor="INK" android:strokeAlpha="0.32" android:strokeWidth="3.2" android:strokeLineCap="round" android:pathData="M54,22 A32,32 0 1,1 26.3,70" />
    <path android:fillColor="INK" android:fillAlpha="0.22" android:pathData="M54,27 C67,27 77,36 77,48 C77,58 68,64 56,64 L52,64 C40,64 31,58 31,48 C31,36 41,27 54,27 Z" />
    <path android:fillColor="INK" android:pathData="M54,29 C62,29 68,34 69,41 C74,42 77,46 77,51 C77,57 72,62 65,62 L43,62 C36,62 31,57 31,51 C31,46 34,42 39,41 C40,34 46,29 54,29 Z" />
    <path android:fillColor="#38FFFFFF" android:pathData="M55,31 C61,31 66,35 67,41 C71,42 74,45 74,49 C69,45 62,43 55,43 C48,43 42,45 38,48 C39,43 42,40 46,39 C47,34 50,31 55,31 Z" />
    <path android:fillColor="#48FFFFFF" android:pathData="M54,35 C58,39 58,45 54,49 C50,45 50,39 54,35 Z" />
    <path android:fillColor="@android:color/transparent" android:strokeColor="#FFFDF7" android:strokeWidth="3.4" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="M54,51 C54,57 52,63 53,74 M53,61 L44,54 M53.5,58 L63,52" />
    <path android:fillColor="INK" android:pathData="M50.5,62 C51.2,67 50.2,72 47.5,75.5 L60.5,75.5 C57.8,72 56.8,67 57.5,62 Z" />
    <path android:fillColor="INK" android:pathData="M34,76 C38,71 45,69.5 54,69.5 C63,69.5 70,71 74,76 C71,78.5 63,79.5 54,79.5 C45,79.5 37,78.5 34,76 Z" />
    <path android:fillColor="#2EFFFFFF" android:pathData="M42,74.5 C46,72.5 50,72 54,72 C58,72 62,72.5 66,74.5 C62,75.3 58,75.6 54,75.6 C50,75.6 46,75.3 42,74.5 Z" />
    <path android:fillColor="#FFFDF7" android:pathData="M73,63 A9.5,9.5 0 1,1 72.99,63 Z" />
    <path android:fillColor="INK" android:pathData="M73,65 A7.5,7.5 0 1,1 72.99,65 Z" />
    <path android:fillColor="@android:color/transparent" android:strokeColor="#FFFDF7" android:strokeWidth="2.4" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="M69.2,72.5 L72.0,75.3 L77.2,69.8" />
    <path android:fillColor="#FFF5CC" android:pathData="M74,31 L75.3,34.2 L78.5,35.5 L75.3,36.8 L74,40 L72.7,36.8 L69.5,35.5 L72.7,34.2 Z" />
    <path android:fillColor="#FFF5CC" android:pathData="M33,34 A2,2 0 1,1 32.99,34 Z" />
'''
def vector(body,viewport=108):return f'''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="{viewport}" android:viewportHeight="{viewport}">{body}\n</vector>\n'''
colors=[]
for species,palette in palettes.items():
    colors.extend([f'    <color name="launcher_{species}_background">{palette["accent"]}</color>',f'    <color name="launcher_{species}_ink">{palette["deep"]}</color>'])
    body=paths.replace('INK',f'@color/launcher_{species}_ink')
    (res/'drawable'/f'ic_habitree_foreground_{species}.xml').write_text(vector(body),encoding='utf-8')
    background=f'<path android:fillColor="@color/launcher_{species}_background" android:pathData="M24,4 H84 Q104,4 104,24 V84 Q104,104 84,104 H24 Q4,104 4,84 V24 Q4,4 24,4 Z" />'
    (res/'mipmap-anydpi'/f'ic_habitree_{species}.xml').write_text(vector(background+body),encoding='utf-8')
    (res/'mipmap-anydpi-v26'/f'ic_habitree_{species}.xml').write_text(f'''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/launcher_{species}_background" />
    <foreground android:drawable="@drawable/ic_habitree_foreground_{species}" />
    <monochrome android:drawable="@drawable/ic_habitree_monochrome" />
</adaptive-icon>
''',encoding='utf-8')
(res/'values/launcher_colors.xml').write_text('<resources>\n'+'\n'.join(colors)+'\n</resources>\n',encoding='utf-8')
(res/'drawable/ic_habitree_monochrome.xml').write_text(vector(paths.replace('INK','@android:color/black')),encoding='utf-8')
(res/'drawable/bio_icon_brand.xml').write_text(vector('<group android:translateX="-18" android:translateY="-18">'+paths.replace('INK','@android:color/black')+'</group>',72),encoding='utf-8')

manifest=ROOT/'app/src/main/AndroidManifest.xml'
text=manifest.read_text(encoding='utf-8')
if 'android:icon=' not in text:text=text.replace('android:label="@string/app_name"','android:label="@string/app_name"\n        android:icon="@mipmap/ic_habitree_succulent"',1)
import re
text=re.sub(r'\s*<activity-alias\b.*?</activity-alias>','',text,flags=re.DOTALL)
aliases=[]
for species in palettes:
    aliases.append(f'''        <activity-alias android:name=".launcher.Icon_{species}"
            android:targetActivity=".LauncherActivity" android:exported="true"
            android:enabled="{'true' if species=='succulent' else 'false'}"
            android:label="@string/app_name" android:icon="@mipmap/ic_habitree_{species}">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity-alias>''')
text=text.replace('    </application>','\n'.join(aliases)+'\n    </application>')
manifest.write_text(text,encoding='utf-8')
print(f'Generated {len(palettes)} tree-colored adaptive/legacy launcher icons and aliases.')
