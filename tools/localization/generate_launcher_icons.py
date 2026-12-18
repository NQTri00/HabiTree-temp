"""Native vector/adaptive HabiTree marks from the same tree palettes as the UI."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

data=json.loads((ROOT/'app/src/debug/assets/bio_reference.json').read_text(encoding='utf-8'))
palettes=data['palettes']
res=ROOT/'app/src/main/res'
for directory in ['drawable','mipmap-anydpi','mipmap-anydpi-v26','values']:(res/directory).mkdir(parents=True,exist_ok=True)
paths='''
    <!-- Subtle sunlit top sheen over the adaptive background -->
    <path android:fillColor="#40FFFFFF" android:pathData="M0,0 H108 V48 Q54,62 0,48 Z" />
    <group android:pivotX="54" android:pivotY="54" android:scaleX="0.88" android:scaleY="0.88">
        <!-- Soft sunlit halo behind emblem -->
        <path android:fillColor="#6BFFFFFF" android:pathData="M54,20 A32,32 0 1,1 53.99,20 Z" />

        <!-- Habit progress ring track (open cleanly around pot base) -->
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="INK"
              android:strokeAlpha="0.16"
              android:strokeWidth="3.8"
              android:strokeLineCap="round"
              android:pathData="M32.5,79.0 A33,33 0 1,1 75.5,79.0" />
        <!-- Active habit streak arc -->
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="INK"
              android:strokeAlpha="0.80"
              android:strokeWidth="3.8"
              android:strokeLineCap="round"
              android:pathData="M32.5,79.0 A33,33 0 1,1 86.2,61.5" />
        <!-- Glowing golden habit milestone node at arc tip -->
        <path android:fillColor="#FFFDF7" android:pathData="M86.2,55.9 A5.6,5.6 0 1,1 86.19,55.9 Z" />
        <path android:fillColor="#F5C542" android:pathData="M86.2,57.5 A4.0,4.0 0 1,1 86.19,57.5 Z" />

        <!-- Soft contact shadow under pot -->
        <path android:fillColor="INK" android:fillAlpha="0.16"
              android:pathData="M40,84.5 A14,2.6 0 1,1 68,84.5 A14,2.6 0 1,1 40,84.5 Z" />

        <!-- Cozy rounded terracotta pot body -->
        <path android:fillColor="#D18057"
              android:pathData="M40.5,67 L67.5,67 L64.2,81.2 Q63.6,84 60.8,84 L47.2,84 Q44.4,84 43.8,81.2 Z" />
        <!-- Right-side depth shading on pot -->
        <path android:fillColor="#59AD5E3A"
              android:pathData="M55,67 L67.5,67 L64.2,81.2 Q63.6,84 60.8,84 L54,84 C58,79 59,73 55,67 Z" />
        <!-- Rim under-shadow -->
        <path android:fillColor="#52AD5E3A"
              android:pathData="M41.2,67 L66.8,67 L66.2,70 L41.8,70 Z" />
        <!-- Rounded pot rim -->
        <path android:fillColor="#B86640"
              android:pathData="M40.6,61.8 H67.4 A3.1,3.1 0 0,1 67.4,68.0 H40.6 A3.1,3.1 0 0,1 40.6,61.8 Z" />
        <!-- Rim top highlight -->
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="#47FFFFFF"
              android:strokeWidth="1.3"
              android:strokeLineCap="round"
              android:pathData="M41,63.6 L62,63.6" />

        <!-- Crisp habit checkmark embossed on pot -->
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="#FFFDF7"
              android:strokeWidth="3.0"
              android:strokeLineCap="round"
              android:strokeLineJoin="round"
              android:pathData="M49.0,75.5 L52.6,79.0 L59.5,72.0" />

        <!-- Graceful organic S-curved stem -->
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="INK"
              android:strokeWidth="3.8"
              android:strokeLineCap="round"
              android:pathData="M54,61.8 C54,54 52.5,48 54.5,41" />

        <!-- Left lush rounded botanical leaf -->
        <path android:fillColor="INK"
              android:pathData="M53.2,54.5 C43,56.5 32.5,49 32.5,38.5 C42.5,36.5 52.2,43.5 53.2,54.5 Z" />
        <path android:fillColor="#24FFFFFF"
              android:pathData="M52.5,53.0 C44,49.5 36,44.5 33.8,39.2 C42.5,37.8 50.5,43.8 52.5,53.0 Z" />
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="#7AFFFFFF"
              android:strokeWidth="1.6"
              android:strokeLineCap="round"
              android:pathData="M52,53.2 C45.5,49.5 40.5,45.2 36.8,41.2" />

        <!-- Right lush rounded botanical leaf -->
        <path android:fillColor="INK"
              android:pathData="M54.2,50.5 C64.5,52.0 75.0,44.5 74.8,34.0 C64.8,32.2 55.2,39.2 54.2,50.5 Z" />
        <path android:fillColor="#38FFFFFF"
              android:pathData="M56.5,46.5 C61.5,39.5 67.5,35.8 73.2,35.2 C71.2,41.0 65.5,46.0 56.5,46.5 Z" />
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="#85FFFFFF"
              android:strokeWidth="1.6"
              android:strokeLineCap="round"
              android:pathData="M55.5,49.2 C62.0,45.5 67.0,41.2 70.6,37.2" />

        <!-- Fresh sprouting top teardrop bud -->
        <path android:fillColor="INK" android:fillAlpha="0.86"
              android:pathData="M54.5,42.0 C49.2,37.2 49.5,30.8 54.8,27.2 C59.8,31.0 59.6,37.5 54.5,42.0 Z" />
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="#80FFFFFF"
              android:strokeWidth="1.4"
              android:strokeLineCap="round"
              android:pathData="M54.6,40.2 C54.6,36.5 54.7,33.2 54.8,30.6" />

        <!-- Golden focus sparkle -->
        <path android:fillColor="#F5C542"
              android:pathData="M41.5,29.0 L42.6,31.6 L45.2,32.7 L42.6,33.8 L41.5,36.4 L40.4,33.8 L37.8,32.7 L40.4,31.6 Z" />
    </group>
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
