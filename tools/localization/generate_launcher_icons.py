"""Native vector/adaptive HabiTree marks from the same tree palettes as the UI."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

data = json.loads((ROOT / 'app/src/debug/assets/bio_reference.json').read_text(encoding='utf-8'))
palettes = data['palettes']
res = ROOT / 'app/src/main/res'
for directory in ['drawable', 'mipmap-anydpi', 'mipmap-anydpi-v26', 'values']:
    (res / directory).mkdir(parents=True, exist_ok=True)

# v4c Iconic Mark: Sculpted Check-Leaf + Symmetrical Open Habit Momentum Arc
# BG  = @color/launcher_{species}_background (rich deep species tone)
# ACC = @color/launcher_{species}_ink        (luminous species accent)
paths = '''
    <group android:pivotX="54" android:pivotY="54" android:scaleX="0.95" android:scaleY="0.95">
        <!-- Symmetrical open habit completion arc (momentum ring with clean gap for leaf tip) -->
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="ACC"
              android:strokeAlpha="0.38"
              android:strokeWidth="4.2"
              android:strokeLineCap="round"
              android:pathData="M81.8,52.0 A27.8,27.8 0 1,1 60.5,27.0" />
        <!-- Continuous left checkmark arm + lower-right shaded leaf facet (seamless closed path) -->
        <path android:fillColor="ACC"
              android:pathData="M31.6,51.6 C33.5,49.7 36.6,49.7 38.5,51.6 L46.0,59.1 L76.6,33.4 C77.9,39.2 77.3,46.0 73.9,52.7 C68.2,63.7 57.2,70.7 45.2,70.9 C43.0,70.9 41.0,70.0 39.5,68.5 L31.6,60.6 C29.7,58.7 29.7,53.5 31.6,51.6 Z" />
        <!-- Upper-left lit leaf facet (crisp warm ivory) -->
        <path android:fillColor="#FFFDF7"
              android:pathData="M46.0,67.2 C44.2,58.4 45.5,49.4 50.6,42.5 C56.8,34.1 67.3,31.1 76.6,33.4 L46.0,67.2 Z" />
        <!-- Recessed negative-space midrib vein (starts inside fold so checkmark elbow stays solid) -->
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="BG"
              android:strokeWidth="2.4"
              android:strokeLineCap="round"
              android:pathData="M48.2,64.4 L67.6,43.2" />
    </group>
'''

monochrome_paths = '''
    <group android:pivotX="54" android:pivotY="54" android:scaleX="0.95" android:scaleY="0.95">
        <path android:fillColor="@android:color/transparent"
              android:strokeColor="@android:color/black"
              android:strokeAlpha="0.45"
              android:strokeWidth="4.2"
              android:strokeLineCap="round"
              android:pathData="M81.8,52.0 A27.8,27.8 0 1,1 60.5,27.0" />
        <path android:fillColor="@android:color/black"
              android:pathData="M31.6,51.6 C33.5,49.7 36.6,49.7 38.5,51.6 L46.0,59.1 L76.6,33.4 C77.9,39.2 77.3,46.0 73.9,52.7 C68.2,63.7 57.2,70.7 45.2,70.9 C43.0,70.9 41.0,70.0 39.5,68.5 L31.6,60.6 C29.7,58.7 29.7,53.5 31.6,51.6 Z" />
        <path android:fillColor="@android:color/black"
              android:fillAlpha="0.72"
              android:pathData="M46.0,67.2 C44.2,58.4 45.5,49.4 50.6,42.5 C56.8,34.1 67.3,31.1 76.6,33.4 L46.0,67.2 Z" />
    </group>
'''


def vector(body, viewport=108):
    return (
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android" '
        f'android:width="108dp" android:height="108dp" '
        f'android:viewportWidth="{viewport}" android:viewportHeight="{viewport}">'
        f'{body}\n</vector>\n'
    )


colors = []
for species, palette in palettes.items():
    # Rich deep tone as adaptive background; luminous accent + ivory as sculpted foreground mark
    colors.extend([
        f'    <color name="launcher_{species}_background">{palette["deep"]}</color>',
        f'    <color name="launcher_{species}_ink">{palette["accent"]}</color>',
    ])
    body = (
        paths
        .replace('ACC', f'@color/launcher_{species}_ink')
        .replace('BG', f'@color/launcher_{species}_background')
    )
    (res / 'drawable' / f'ic_habitree_foreground_{species}.xml').write_text(vector(body), encoding='utf-8')
    background = (
        f'\n    <path android:fillColor="@color/launcher_{species}_background" '
        f'android:pathData="M24,4 H84 Q104,4 104,24 V84 Q104,104 84,104 H24 Q4,104 4,84 V24 Q4,4 24,4 Z" />'
    )
    (res / 'mipmap-anydpi' / f'ic_habitree_{species}.xml').write_text(vector(background + body), encoding='utf-8')
    (res / 'mipmap-anydpi-v26' / f'ic_habitree_{species}.xml').write_text(
        f'''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/launcher_{species}_background" />
    <foreground android:drawable="@drawable/ic_habitree_foreground_{species}" />
    <monochrome android:drawable="@drawable/ic_habitree_monochrome" />
</adaptive-icon>
''',
        encoding='utf-8',
    )

(res / 'values/launcher_colors.xml').write_text('<resources>\n' + '\n'.join(colors) + '\n</resources>\n', encoding='utf-8')
(res / 'drawable/ic_habitree_monochrome.xml').write_text(vector(monochrome_paths), encoding='utf-8')
(res / 'drawable/bio_icon_brand.xml').write_text(
    vector('<group android:translateX="-18" android:translateY="-18">' + monochrome_paths + '</group>', 72),
    encoding='utf-8',
)

manifest = ROOT / 'app/src/main/AndroidManifest.xml'
text = manifest.read_text(encoding='utf-8')
if 'android:icon=' not in text:
    text = text.replace(
        'android:label="@string/app_name"',
        'android:label="@string/app_name"\n        android:icon="@mipmap/ic_habitree_succulent"',
        1,
    )
text = re.sub(r'\s*<activity-alias\b.*?</activity-alias>', '', text, flags=re.DOTALL)
aliases = []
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
text = text.replace('    </application>', '\n'.join(aliases) + '\n    </application>')
manifest.write_text(text, encoding='utf-8')
print(f'Generated {len(palettes)} v4c iconic launcher icons and aliases.')
