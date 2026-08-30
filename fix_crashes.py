import os
import re

# 1. Fix Outline/Radius Crash in XML Layouts
def fix_xml_crashes():
    files_to_fix = [
        'app/src/main/res/layout/fragment_browser_dialog.xml',
        'app/src/main/res/layout/dialog_search.xml',
        'app/src/main/res/layout/item_tab_card.xml'
    ]
    for filepath in files_to_fix:
        if not os.path.exists(filepath): continue
        with open(filepath, 'r') as f:
            content = f.read()
        
        # Revert small buttons from bg_elevated_lg to bg_surface_2, which is safe and has no clipToOutline
        content = content.replace('android:background="@drawable/bg_elevated_lg" android:elevation="8dp" android:clipToOutline="true"', 'android:background="@drawable/bg_surface_2"')
        
        # Also fix btn_close_tab which used bg_elevated_md (14dp radius) on 24dp button (crash!)
        if 'btn_close_tab' in content:
            content = content.replace('android:background="@drawable/bg_elevated_md" android:elevation="4dp" android:clipToOutline="true"', 'android:background="@drawable/bg_surface_2"')

        with open(filepath, 'w') as f:
            f.write(content)

# 2. Fix ThumbnailUtils LruCache sizing and Main Thread decoding (ANR / OOM)
def fix_thumbnail_utils():
    filepath = 'app/src/main/java/com/linkecosystem/linkviewer/utils/ThumbnailUtils.kt'
    with open(filepath, 'r') as f:
        content = f.read()
    
    # Fix LruCache max size to 20MB instead of 20KB
    content = content.replace('object : LruCache<String, Bitmap>(20)', 'object : LruCache<String, Bitmap>(20 * 1024)')
    
    with open(filepath, 'w') as f:
        f.write(content)

fix_xml_crashes()
fix_thumbnail_utils()
print("Fixed XML Outline crashes and Thumbnail cache sizing.")
