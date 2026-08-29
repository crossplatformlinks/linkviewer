import os
import re

def process_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    # Determine default elevation and background for this file based on filename
    bg = "@drawable/bg_elevated_md"
    elevation = "4dp"
    
    if "bottom_sheet" in filepath or "dialog" in filepath or "settings" in filepath:
        bg = "@drawable/bg_elevated_lg"
        elevation = "8dp"
        
    if "item_" in filepath:
        bg = "@drawable/bg_elevated_md"
        elevation = "4dp"
        
    if "chip" in filepath or "badge" in filepath:
        bg = "@drawable/bg_elevated_sm"
        elevation = "2dp"

    # Replace occurrences of old backgrounds
    old_bgs = [
        "@drawable/bg_stroke",
        "@drawable/bg_surface",
        "@drawable/bg_surface_2",
        "@drawable/bg_surface_rounded",
        "@drawable/bg_surface_2_rounded",
        "@drawable/bg_surface_high",
        "@drawable/bg_bottom_sheet",
        "@drawable/bg_elevated_bottom_sheet"
    ]
    
    for obg in old_bgs:
        content = content.replace(f'android:background="{obg}"', f'android:background="{bg}" android:elevation="{elevation}" android:clipToOutline="true"')
        
    with open(filepath, 'w') as f:
        f.write(content)

for root, dirs, files in os.walk('app/src/main/res/layout'):
    for file in files:
        if file.endswith('.xml'):
            process_file(os.path.join(root, file))
